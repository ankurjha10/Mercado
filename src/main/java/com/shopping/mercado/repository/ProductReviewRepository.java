package com.shopping.mercado.repository;

import com.shopping.mercado.entity.ProductReview;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProductReviewRepository extends JpaRepository<ProductReview, UUID> {
    Page<ProductReview> findByProduct_Id(UUID productId, Pageable pageable);
    Optional<ProductReview> findByProduct_IdAndCustomer_UserId(UUID productId, UUID userId);
    boolean existsByProduct_IdAndCustomer_UserId(UUID productId, UUID userId);
    long countByProduct_Id(UUID productId);
    void deleteByProduct_Id(UUID productId);

    @Query("SELECT AVG(r.rating) FROM ProductReview r WHERE r.product.id = :productId")
    Double findAverageRatingByProductId(@Param("productId") UUID productId);
}
