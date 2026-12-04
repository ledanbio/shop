package org.ledanbio.shop.order.kafka.domain;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.time.Instant;
import java.util.Map;

/**
 * Canonical event envelope published to Kafka by the outbox relay.
 *
 * <p>{@code payload} is the raw JSON string of the business payload (already
 * serialized when the event was written to the outbox), so the relay does not
 * need a full DTO model. Consumers parse the envelope and then the payload as
 * their own records.</p>
 *
 * <p>Events are keyed by {@code aggregateId} (order id) at publish time so
 * Kafka keeps per-order ordering across the saga.</p>
 */
public record IntegrationEvent(
        String eventId,
        String eventType,
        String aggregateId,
        String payload,
        Instant occurredAt
) {

    private static final ObjectMapper MAPPER = new ObjectMapper().registerModule(new JavaTimeModule());

    public String toEnvelopeJson() {
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> payloadObject = MAPPER.readValue(payload, Map.class);
            return MAPPER.writeValueAsString(Map.of(
                    "schemaVersion", 1,
                    "eventId", eventId,
                    "eventType", eventType,
                    "aggregateId", aggregateId,
                    "payload", payloadObject,
                    "occurredAt", occurredAt.toString()
            ));
        } catch (Exception e) {
            throw new IllegalStateException("Cannot serialize integration event " + eventId, e);
        }
    }

    public static IntegrationEvent fromEnvelopeJson(String json, ObjectMapper mapper) {
        try {
            var node = mapper.readTree(json);
            return new IntegrationEvent(
                    node.path("eventId").asText(),
                    node.path("eventType").asText(),
                    node.path("aggregateId").asText(null),
                    node.path("payload").toString(),
                    Instant.parse(node.path("occurredAt").asText())
            );
        } catch (Exception e) {
            throw new IllegalArgumentException("Cannot parse integration event envelope", e);
        }
    }
}
