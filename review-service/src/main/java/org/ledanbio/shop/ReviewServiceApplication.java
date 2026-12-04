package org.ledanbio.shop;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * review-service (plan step 8): owns reviews and review_images, publishes
 * ReviewApproved / ReviewRejected / ReviewDeleted to {@code review.events}
 * via a transactional outbox. catalog-service consumes those events and
 * recomputes product rating aggregates asynchronously.
 */
@SpringBootApplication
@EnableKafka
@EnableScheduling
public class ReviewServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ReviewServiceApplication.class, args);
    }
}