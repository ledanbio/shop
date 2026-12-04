package org.ledanbio.shop.review.kafka.outbox;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    @Query("SELECT e FROM OutboxEvent e WHERE e.publishedAt IS NULL ORDER BY e.id ASC")
    List<OutboxEvent> findPending(Pageable pageable);

    @Query("SELECT COUNT(e) > 0 FROM OutboxEvent e WHERE e.eventId = :eventId")
    boolean existsByEventId(@Param("eventId") String eventId);

    Optional<OutboxEvent> findByEventId(String eventId);

    @Modifying
    @Query("UPDATE OutboxEvent e SET e.publishedAt = :publishedAt WHERE e.id = :id")
    int markPublished(@Param("id") Long id, @Param("publishedAt") Instant publishedAt);
}