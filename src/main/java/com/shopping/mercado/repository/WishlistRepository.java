package com.shopping.mercado.repository;

import com.shopping.mercado.entity.WishlistItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface WishlistRepository extends JpaRepository<WishlistItem, UUID> {
    Page<WishlistItem> findByCustomer_UserId(UUID userId, Pageable pageable);
    Optional<WishlistItem> findByCustomer_UserIdAndProduct_Id(UUID userId, UUID productId);
    boolean existsByCustomer_UserIdAndProduct_Id(UUID userId, UUID productId);
    void deleteByCustomer_UserId(UUID userId);
    void deleteByProduct_Id(UUID productId);
}
