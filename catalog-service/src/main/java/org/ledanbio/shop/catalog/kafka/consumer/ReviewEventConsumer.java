package org.ledanbio.shop.catalog.kafka.consumer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ledanbio.shop.catalog.kafka.domain.EventTypes;
import org.ledanbio.shop.catalog.kafka.idempotency.IdempotentConsumer;
import org.ledanbio.shop.catalog.service.RatingUpdateService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Consumes {@code review.events} (producer: review-service, plan step 8) and
 * updates the product rating aggregates asynchronously — instead of the old
 * nightly {@code ReviewRatingScheduler} batch in the monolith.
 *
 * <p>review-service ships the already-computed {@code ratingAverage} and
 * {@code reviewsCount} in the payload (event-carried derived state), so this
 * consumer is a pure idempotent projection: applying the same event twice
 * yields the same values. Duplicate redelivery is skipped via the
 * {@link IdempotentConsumer} dedup marker. The eventual-consistency window
 * between a moderation decision and the visible rating is seconds and is
 * explicitly accepted (plan step 8).</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReviewEventConsumer {

    public static final String CONSUMER_NAME = "catalog-service.review-events";

    private final RatingUpdateService ratingUpdateService;
    private final IdempotentConsumer idempotentConsumer;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "${app.kafka.topic.review-events:review.events}",
            groupId = "catalog-service", containerFactory = "kafkaListenerContainerFactory")
    @Transactional
    public void onReviewEvent(String envelopeJson) {
        JsonNode envelope;
        try {
            envelope = objectMapper.readTree(envelopeJson);
        } catch (Exception e) {
            log.error("Malformed review event, cannot parse: {}", envelopeJson, e);
            throw new IllegalStateException("Cannot parse review event envelope", e);
        }

        int schemaVersion = envelope.path("schemaVersion").asInt(1);
        if (schemaVersion != 1) {
            throw new IllegalArgumentException("Unsupported review event schema version: " + schemaVersion);
        }
        String eventId = envelope.path("eventId").asText();
        String eventType = envelope.path("eventType").asText();
        JsonNode payload = envelope.path("payload");

        boolean processed = idempotentConsumer.process(CONSUMER_NAME, eventId, () -> {
            if (payload.has("productId") && payload.has("ratingAverage") && payload.has("reviewsCount")) {
                long productId = payload.path("productId").asLong();
                double ratingAverage = payload.path("ratingAverage").asDouble(0.0);
                long reviewsCount = payload.path("reviewsCount").asLong(0);
                ratingUpdateService.applyRating(productId, ratingAverage, reviewsCount);
            } else {
                log.warn("Rating event {} for review {} missing aggregate fields; skipped",
                        eventType, payload.path("reviewId").asText("?"));
            }
        });
        if (processed) {
            log.info("Rating event {} applied (reviewId={}, productId={})", eventType,
                    payload.path("reviewId").asText("?"), payload.path("productId").asText("?"));
        } else {
            log.debug("Rating event {} for review {} already processed; skipping", eventType,
                    payload.path("reviewId").asText("?"));
        }
    }
}
