package org.ledanbio.shop.review.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ledanbio.shop.review.client.CatalogClient;
import org.ledanbio.shop.review.client.OrderClient;
import org.ledanbio.shop.review.kafka.domain.EventTypes;
import org.ledanbio.shop.review.kafka.outbox.OutboxEventPublisher;
import org.ledanbio.shop.review.model.dto.CreateReviewRequest;
import org.ledanbio.shop.review.model.dto.ReviewResponse;
import org.ledanbio.shop.review.model.entity.Review;
import org.ledanbio.shop.review.model.enums.ReviewStatus;
import org.ledanbio.shop.review.model.exception.BadRequestException;
import org.ledanbio.shop.review.model.exception.ResourceNotFoundException;
import org.ledanbio.shop.review.repository.ReviewRepository;
import org.ledanbio.shop.review.security.AuthenticatedUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final CatalogClient catalogClient;
    private final OrderClient orderClient;
    private final OutboxEventPublisher outboxEventPublisher;

    @Transactional(readOnly = true)
    public Page<ReviewResponse> getApproved(Long productId, Pageable pageable) {
        return reviewRepository.findByProductIdAndStatusOrderByCreatedAtDesc(productId, ReviewStatus.APPROVED, pageable)
                .map(this::toResponse);
    }

    @Transactional
    public ReviewResponse create(Long productId, AuthenticatedUser user, CreateReviewRequest request) {
        if (!catalogClient.isActiveProduct(productId)) {
            throw new BadRequestException("Нельзя оставить отзыв о несуществующем или удалённом товаре");
        }
        if (!orderClient.hasDeliveredProduct(user.id(), productId, request.orderId())) {
            throw new BadRequestException("Оставить отзыв можно только о купленном и доставленном товаре");
        }
        if (reviewRepository.existsByUserIdAndProductIdAndOrderId(user.id(), productId, request.orderId())) {
            throw new BadRequestException("Отзыв для этого заказа уже существует");
        }
        Review review = Review.builder()
                .userId(user.id())
                .authorName(user.email())
                .productId(productId)
                .orderId(request.orderId())
                .rating(request.rating())
                .title(request.title())
                .text(request.text())
                .build();
        return toResponse(reviewRepository.save(review));
    }

    /**
     * Moderation: change the review status. When the new status is APPROVED,
     * REJECTED (or the review is deleted), an integration event is written to
     * the transactional outbox in the same transaction. catalog-service
     * consumes {@code review.events} and recomputes the product rating
     * aggregates asynchronously (plan step 8). The rating window of seconds of
     * eventual consistency is explicitly accepted.
     */
    @Transactional
    public ReviewResponse updateStatus(Long id, ReviewStatus status) {
        Review review = reviewRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Отзыв не найден"));
        ReviewStatus oldStatus = review.getStatus();
        review.setStatus(status);

        // Any transition that changes the set of APPROVED reviews of the product
        // recomputes the rating aggregate here (source of truth) and ships it in
        // the event, so catalog-service applies the derived value idempotently.
        if (status != oldStatus) {
            publishRatingEventIfNeeded(review);
        }
        return toResponse(review);
    }

    @Transactional
    public void delete(Long id) {
        Review review = reviewRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Отзыв не найден"));
        if (review.getStatus() == ReviewStatus.APPROVED) {
            publishRatingEvent(EventTypes.REVIEW_DELETED, review);
        }
        reviewRepository.delete(review);
    }

    /**
     * Publishes a rating event when the status transition affects the product's
     * rating aggregate: APPROVED -> added, REJECTED (from APPROVED) -> removed,
     * DELETE of an APPROVED review -> removed.
     */
    private void publishRatingEventIfNeeded(Review review) {
        ReviewStatus status = review.getStatus();
        if (status == ReviewStatus.APPROVED || status == ReviewStatus.REJECTED) {
            publishRatingEvent(eventFor(status), review);
        }
    }

    private void publishRatingEvent(String eventType, Review review) {
        ReviewRepository.RatingAggregate aggregate =
                reviewRepository.findAggregateByProductIdAndStatus(review.getProductId(), ReviewStatus.APPROVED);
        double average = aggregate == null || aggregate.getAverageRating() == null ? 0.0 : aggregate.getAverageRating();
        long count = aggregate == null || aggregate.getReviewCount() == null ? 0L : aggregate.getReviewCount();
        outboxEventPublisher.publish(eventType, String.valueOf(review.getId()), Map.of(
                "reviewId", review.getId(),
                "productId", review.getProductId(),
                "userId", review.getUserId(),
                "rating", review.getRating(),
                "status", review.getStatus().name(),
                "ratingAverage", Math.round(average * 100.0) / 100.0,
                "reviewsCount", count
        ));
        log.info("Rating event {} queued for product {} (ratingAverage={}, reviewsCount={})",
                eventType, review.getProductId(), Math.round(average * 100.0) / 100.0, count);
    }

    private String eventFor(ReviewStatus status) {
        return switch (status) {
            case APPROVED -> EventTypes.REVIEW_APPROVED;
            case REJECTED -> EventTypes.REVIEW_REJECTED;
            default -> throw new IllegalArgumentException("No event for status " + status);
        };
    }

    private ReviewResponse toResponse(Review review) {
        return new ReviewResponse(review.getId(), review.getProductId(), review.getUserId(),
                review.getAuthorName(), review.getRating(), review.getTitle(), review.getText(),
                review.getStatus(), List.copyOf(review.getImageUrls()), review.getCreatedAt());
    }
}