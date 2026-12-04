package com.shopping.mercado.repository;

import com.shopping.mercado.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProductRepository extends JpaRepository<Product, UUID>, JpaSpecificationExecutor<Product> {
    Optional<Product> findProductByName(String name);
    Page<Product> findByCategory_CategoryId(UUID categoryId, Pageable pageable);
    Page<Product> findBySeller_SellerId(UUID sellerId, Pageable pageable);
}
