package com.shopping.mercado.repository;

import com.shopping.mercado.entity.ProductImages;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ProductImageRepository extends JpaRepository<ProductImages, UUID> {
    List<ProductImages> findByProduct_IdOrderByDisplayOrderAsc(UUID productId);
}
