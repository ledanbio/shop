package org.ledanbio.shop.order.kafka.idempotency;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ConsumedEventRepository extends JpaRepository<ConsumedEvent, Long> {

    boolean existsByEventId(String eventId);

    boolean existsByEventIdAndConsumer(String eventId, String consumer);
}