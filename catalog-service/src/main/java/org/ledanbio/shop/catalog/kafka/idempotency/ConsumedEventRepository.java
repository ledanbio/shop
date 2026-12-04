package org.ledanbio.shop.catalog.kafka.idempotency;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ConsumedEventRepository extends JpaRepository<ConsumedEvent, Long> {

    boolean existsByEventIdAndConsumer(String eventId, String consumer);
}