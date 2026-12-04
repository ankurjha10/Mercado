package com.shopping.mercado.repository;

import com.shopping.mercado.entity.Orders;
import com.shopping.mercado.entity.enums.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<Orders, UUID> {
    List<Orders> findByCustomer_UserId(UUID customerId);
    Page<Orders> findByCustomer_UserId(UUID customerId, Pageable pageable);
    List<Orders> findByOrderItems_Seller_SellerId(UUID sellerId);
    Page<Orders> findDistinctByOrderItems_Seller_SellerId(UUID sellerId, Pageable pageable);
    Page<Orders> findByOrderStatus(OrderStatus status, Pageable pageable);
    boolean existsByShippingAddress_AddressId(UUID addressId);
}
