package org.ledanbio.shop.service;

import lombok.RequiredArgsConstructor;
import org.ledanbio.shop.handler.exception.BadRequestException;
import org.ledanbio.shop.handler.exception.ResourceNotFoundException;
import org.ledanbio.shop.model.dto.CreateReviewRequest;
import org.ledanbio.shop.model.dto.ReviewResponse;
import org.ledanbio.shop.model.entity.Product;
import org.ledanbio.shop.model.entity.Review;
import org.ledanbio.shop.model.entity.User;
import org.ledanbio.shop.model.enums.ReviewStatus;
import org.ledanbio.shop.repository.ProductRepository;
import org.ledanbio.shop.repository.ReviewRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @RequiredArgsConstructor
public class ReviewService {
    private final ReviewRepository reviewRepository;
    private final ProductRepository productRepository;

    @Transactional(readOnly = true)
    public Page<ReviewResponse> getApproved(Long productId, Pageable pageable) {
        return reviewRepository.findByProductIdAndStatusOrderByCreatedAtDesc(productId, ReviewStatus.APPROVED, pageable)
                .map(this::toResponse);
    }

    @Transactional
    public ReviewResponse create(Long productId, User user, CreateReviewRequest request) {
        Product product = productRepository.findActiveById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Товар не найден"));
        if (!reviewRepository.hasDeliveredProduct(request.orderId(), user.getId(), productId)) {
            throw new BadRequestException("Оставить отзыв можно только о купленном и доставленном товаре");
        }
        if (reviewRepository.existsByUserIdAndProductIdAndOrderId(user.getId(), productId, request.orderId())) {
            throw new BadRequestException("Отзыв для этого заказа уже существует");
        }
        Review review = Review.builder().user(user).product(product).orderId(request.orderId())
                .rating(request.rating()).title(request.title()).text(request.text()).build();
        return toResponse(reviewRepository.save(review));
    }

    @Transactional
    public ReviewResponse updateStatus(Long id, ReviewStatus status) {
        Review review = reviewRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Отзыв не найден"));
        review.setStatus(status);
        return toResponse(review);
    }

    private ReviewResponse toResponse(Review review) {
        User user = review.getUser();
        return new ReviewResponse(review.getId(), review.getProduct().getId(), user.getId(),
                user.getFirstName(), review.getRating(), review.getTitle(), review.getText(),
                review.getStatus(), review.getImageUrls(), review.getCreatedAt());
    }
}
