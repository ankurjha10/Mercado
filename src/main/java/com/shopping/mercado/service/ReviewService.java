package com.shopping.mercado.service;

import com.shopping.mercado.dto.review.ProductReviewSummaryResponse;
import com.shopping.mercado.dto.review.ReviewRequest;
import com.shopping.mercado.dto.review.ReviewResponse;
import com.shopping.mercado.entity.Product;
import com.shopping.mercado.entity.ProductReview;
import com.shopping.mercado.entity.User;
import com.shopping.mercado.repository.ProductRepository;
import com.shopping.mercado.repository.ProductReviewRepository;
import com.shopping.mercado.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ProductReviewRepository reviewRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public ProductReviewSummaryResponse getProductReviews(UUID productId, Pageable pageable) {
        if (!productRepository.existsById(productId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found with id: " + productId);
        }

        Page<ReviewResponse> reviews = reviewRepository.findByProduct_Id(productId, pageable)
                .map(this::toResponse);
        Double avg = reviewRepository.findAverageRatingByProductId(productId);
        long count = reviewRepository.countByProduct_Id(productId);

        return ProductReviewSummaryResponse.builder()
                .averageRating(avg != null ? Math.round(avg * 100.0) / 100.0 : 0.0)
                .totalReviews(count)
                .reviews(reviews)
                .build();
    }

    @Transactional
    @CacheEvict(value = "products", allEntries = true)
    public ReviewResponse createReview(UUID productId, UUID userId, ReviewRequest request) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found with id: " + productId));

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (reviewRepository.existsByProduct_IdAndCustomer_UserId(productId, userId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "You have already reviewed this product. Update your existing review instead.");
        }

        ProductReview review = ProductReview.builder()
                .product(product)
                .customer(user)
                .rating(request.getRating())
                .title(request.getTitle() != null ? request.getTitle().trim() : null)
                .comment(request.getComment().trim())
                .build();

        return toResponse(reviewRepository.save(review));
    }

    @Transactional
    @CacheEvict(value = "products", allEntries = true)
    public ReviewResponse updateReview(UUID reviewId, UUID userId, ReviewRequest request) {
        ProductReview review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Review not found: " + reviewId));

        if (!review.getCustomer().getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only update your own review");
        }

        review.setRating(request.getRating());
        review.setTitle(request.getTitle() != null ? request.getTitle().trim() : null);
        review.setComment(request.getComment().trim());

        return toResponse(reviewRepository.save(review));
    }

    @Transactional
    @CacheEvict(value = "products", allEntries = true)
    public void deleteReview(UUID reviewId, UUID userId, boolean isAdmin) {
        ProductReview review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Review not found: " + reviewId));

        if (!isAdmin && !review.getCustomer().getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only delete your own review");
        }

        reviewRepository.delete(review);
    }

    private ReviewResponse toResponse(ProductReview review) {
        User author = review.getCustomer();
        String reviewerName = (author.getName() != null && !author.getName().isBlank())
                ? author.getName()
                : author.getUsername();

        return ReviewResponse.builder()
                .reviewId(review.getReviewId())
                .productId(review.getProduct().getId())
                .userId(author.getUserId())
                .reviewerName(reviewerName)
                .rating(review.getRating())
                .title(review.getTitle())
                .comment(review.getComment())
                .createdAt(review.getCreatedAt())
                .updatedAt(review.getUpdatedAt())
                .build();
    }
}
