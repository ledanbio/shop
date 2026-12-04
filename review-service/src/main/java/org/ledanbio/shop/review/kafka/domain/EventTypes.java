package org.ledanbio.shop.review.kafka.domain;

/**
 * Event type constants for review.events (plan step 8).
 *
 * <p>review-service publishes ReviewApproved / ReviewRejected / ReviewDeleted;
 * catalog-service consumes them to recompute product rating aggregates
 * asynchronously (the old monolith {@code ReviewRatingScheduler} is removed —
 * aggregation now reacts to moderation events instead of a nightly batch).</p>
 */
public final class EventTypes {

    private EventTypes() {
    }

    // review.events (producer: review-service)
    public static final String REVIEW_APPROVED = "ReviewApproved";
    public static final String REVIEW_REJECTED = "ReviewRejected";
    public static final String REVIEW_DELETED = "ReviewDeleted";
}