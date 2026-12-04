package org.ledanbio.shop.catalog.kafka.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.ledanbio.shop.catalog.kafka.idempotency.IdempotentConsumer;
import org.ledanbio.shop.catalog.service.RatingUpdateService;

import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit test for the {@code review.events} consumer (plan step 8): a ReviewApproved
 * envelope carrying the derived aggregate is applied exactly once.
 */
class ReviewEventConsumerTest {

    private final RatingUpdateService ratingUpdateService = mock(RatingUpdateService.class);
    private final IdempotentConsumer idempotentConsumer = mock(IdempotentConsumer.class);
    private final ReviewEventConsumer consumer =
            new ReviewEventConsumer(ratingUpdateService, idempotentConsumer, new ObjectMapper());

    @Test
    void appliesReviewApprovedEventWithDerivedAggregate() {
        String envelope = """
                {
                  "eventId": "5:abcdef",
                  "eventType": "ReviewApproved",
                  "aggregateId": "5",
                  "payload": {
                    "reviewId": 5,
                    "productId": 4242,
                    "userId": 7,
                    "rating": 5,
                    "status": "APPROVED",
                    "ratingAverage": 4.67,
                    "reviewsCount": 3
                  },
                  "occurredAt": "2026-08-28T12:00:00Z"
                }
                """;

        when(idempotentConsumer.process(
                eq(ReviewEventConsumer.CONSUMER_NAME), eq("5:abcdef"), org.mockito.ArgumentMatchers.any()))
                .thenAnswer(invocation -> {
                    Runnable action = invocation.getArgument(2);
                    action.run();
                    return true;
                });

        consumer.onReviewEvent(envelope);

        verify(ratingUpdateService).applyRating(eq(4242L), anyDouble(), eq(3L));
    }

    @Test
    void ignoresEventWithoutAggregateFields() {
        String envelope = """
                {
                  "eventId": "6:abc",
                  "eventType": "ReviewApproved",
                  "aggregateId": "6",
                  "payload": {"reviewId": 6, "productId": 1, "status": "APPROVED"},
                  "occurredAt": "2026-08-28T12:00:00Z"
                }
                """;

        when(idempotentConsumer.process(
                eq(ReviewEventConsumer.CONSUMER_NAME), eq("6:abc"), org.mockito.ArgumentMatchers.any()))
                .thenAnswer(invocation -> {
                    Runnable action = invocation.getArgument(2);
                    action.run();
                    return true;
                });

        consumer.onReviewEvent(envelope);

        verify(ratingUpdateService, org.mockito.Mockito.never())
                .applyRating(org.mockito.ArgumentMatchers.anyLong(), anyDouble(), org.mockito.ArgumentMatchers.anyLong());
    }
}