package org.ledanbio.shop.review.integration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.ledanbio.shop.review.client.CatalogClient;
import org.ledanbio.shop.review.client.OrderClient;
import org.ledanbio.shop.review.kafka.outbox.OutboxEvent;
import org.ledanbio.shop.review.kafka.outbox.OutboxEventRepository;
import org.ledanbio.shop.review.model.entity.Review;
import org.ledanbio.shop.review.repository.ReviewRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

/**
 * Review moderation flow over the real HTTP API (Postgres + Kafka from
 * Testcontainers). The catalog/order internal APIs are mocked because those
 * services run as separate processes.
 */
class ReviewFlowIntegrationTest extends AbstractIntegrationTest {

    private static final Long PRODUCT_ID = 4242L;
    private static final Long USER_ID = 7L;

    @MockitoBean
    private CatalogClient catalogClient;

    @MockitoBean
    private OrderClient orderClient;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @BeforeEach
    void cleanDatabase() {
        // The shared Testcontainers database persists across test methods
        // (JUnit runs them in hash order), so reset the per-service tables.
        outboxEventRepository.deleteAll();
        reviewRepository.deleteAll();
    }

    @Test
    void createReviewRequiresDeliveredOrderAndQueuesRatingEventOnApproval() {
        when(catalogClient.isActiveProduct(PRODUCT_ID)).thenReturn(true);
        when(orderClient.hasDeliveredProduct(USER_ID, PRODUCT_ID, 9001L)).thenReturn(true);

        String token = generateToken(USER_ID, "reviewer@test.dev", "ROLE_USER");
        Map<String, Object> body = Map.of(
                "rating", 5,
                "title", "Отличный товар",
                "text", "Работает отлично",
                "orderId", 9001L);

        // create review -> PENDING
        ResponseEntity<Map> created = rest.exchange("/api/v1/products/" + PRODUCT_ID + "/reviews", HttpMethod.POST,
                new HttpEntity<>(body, jsonHeaders(token)), Map.class);
        assertEquals(HttpStatus.CREATED, created.getStatusCode());
        Map<?, ?> createdBody = created.getBody();
        assertEquals("PENDING", String.valueOf(createdBody.get("status")));
        Number reviewId = (Number) createdBody.get("id");

        assertEquals(1, reviewRepository.count());
        assertEquals(0, outboxEventRepository.count(),
                "no event should be queued for a plain creation (PENDING)");

        // admin approves -> ReviewApproved event queued with computed aggregate
        HttpHeaders adminHeaders = gatewayAdminHeaders(1L, "admin@test.dev");
        ResponseEntity<Map> approved = rest.exchange(
                "/api/v1/admin/reviews/" + reviewId.longValue() + "/status", HttpMethod.PATCH,
                new HttpEntity<>(Map.of("status", "APPROVED"), adminHeaders), Map.class);
        assertEquals(HttpStatus.OK, approved.getStatusCode());
        assertEquals("APPROVED", String.valueOf(approved.getBody().get("status")));

        assertTrue(outboxEventRepository.count() >= 1, "ReviewApproved must be queued in the outbox");
        OutboxEvent event = outboxEventRepository.findAll().get(0);
        assertEquals("ReviewApproved", event.getEventType());
        assertTrue(event.getPayload().contains("\"productId\":" + PRODUCT_ID));
        assertTrue(event.getPayload().contains("\"ratingAverage\":5.0"));
        assertTrue(event.getPayload().contains("\"reviewsCount\":1"));

        // public listing returns only APPROVED reviews
        ResponseEntity<Map> list = rest.exchange("/api/v1/products/" + PRODUCT_ID + "/reviews", HttpMethod.GET,
                new HttpEntity<>(jsonHeaders(null)), Map.class);
        assertEquals(HttpStatus.OK, list.getStatusCode());
        assertEquals(1, ((Number) ((Map<?, ?>) list.getBody()).get("totalElements")).intValue());
    }

    @Test
    void rejectionQueuesReviewRejectedEvent() {
        // seed a PENDING review directly
        Review review = reviewRepository.save(Review.builder()
                .userId(USER_ID)
                .authorName("u@test.dev")
                .productId(PRODUCT_ID)
                .orderId(9002L)
                .rating(3)
                .title("Норм")
                .text("так себе")
                .build());

        HttpHeaders adminHeaders = gatewayAdminHeaders(1L, "admin@test.dev");
        ResponseEntity<Map> rejected = rest.exchange(
                "/api/v1/admin/reviews/" + review.getId() + "/status", HttpMethod.PATCH,
                new HttpEntity<>(Map.of("status", "REJECTED"), adminHeaders), Map.class);
        assertEquals(HttpStatus.OK, rejected.getStatusCode());
        assertEquals("REJECTED", String.valueOf(rejected.getBody().get("status")));

        assertTrue(outboxEventRepository.count() >= 1);
        OutboxEvent event = outboxEventRepository.findAll().get(0);
        assertEquals("ReviewRejected", event.getEventType());
        assertTrue(event.getPayload().contains("\"reviewsCount\":0"));
    }

    @Test
    void gatewayTrustedIdentityHeadersWorkForReview() {
        when(catalogClient.isActiveProduct(PRODUCT_ID)).thenReturn(true);
        when(orderClient.hasDeliveredProduct(USER_ID, PRODUCT_ID, 9003L)).thenReturn(true);

        HttpHeaders headers = gatewayUserHeaders(USER_ID, "gw-user@test.ru");
        ResponseEntity<Map> created = rest.exchange("/api/v1/products/" + PRODUCT_ID + "/reviews", HttpMethod.POST,
                new HttpEntity<>(Map.of("rating", 4, "title", "хорошо", "text", "нормально", "orderId", 9003L),
                        headers), Map.class);
        assertEquals(HttpStatus.CREATED, created.getStatusCode());
        assertEquals(USER_ID.longValue(), ((Number) created.getBody().get("userId")).longValue());
    }

    @Test
    void reviewListingIsPublicWithoutToken() {
        reviewRepository.save(Review.builder()
                .userId(USER_ID).authorName("a@t.dev").productId(PRODUCT_ID).orderId(9004L)
                .rating(5).title("топ").text("лучший")
                .build());

        ResponseEntity<Map> list = rest.exchange("/api/v1/products/" + PRODUCT_ID + "/reviews", HttpMethod.GET,
                new HttpEntity<>(jsonHeaders(null)), Map.class);
        assertEquals(HttpStatus.OK, list.getStatusCode());
    }

    @Test
    void duplicateReviewForSameOrderIsRejected() {
        when(catalogClient.isActiveProduct(PRODUCT_ID)).thenReturn(true);
        when(orderClient.hasDeliveredProduct(anyLong(), anyLong(), anyLong())).thenReturn(true);

        String token = generateToken(USER_ID, "dup@test.dev", "ROLE_USER");
        Map<String, Object> body = Map.of(
                "rating", 5, "title", "once", "text", "only once", "orderId", 9010L);

        ResponseEntity<Map> first = rest.exchange("/api/v1/products/" + PRODUCT_ID + "/reviews", HttpMethod.POST,
                new HttpEntity<>(body, jsonHeaders(token)), Map.class);
        assertEquals(HttpStatus.CREATED, first.getStatusCode());

        ResponseEntity<Map> second = rest.exchange("/api/v1/products/" + PRODUCT_ID + "/reviews", HttpMethod.POST,
                new HttpEntity<>(body, jsonHeaders(token)), Map.class);
        assertEquals(HttpStatus.BAD_REQUEST, second.getStatusCode());
        assertTrue(second.getBody().get("detail") != null,
                "duplicate review should return a ProblemDetail with a detail message");
    }
}