package com.shopping.mercado.repository;

import com.shopping.mercado.entity.ReturnRequest;
import com.shopping.mercado.entity.enums.ReturnStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ReturnRequestRepository extends JpaRepository<ReturnRequest, UUID> {
    Optional<ReturnRequest> findByOrder_OrderId(UUID orderId);
    boolean existsByOrder_OrderId(UUID orderId);
    Page<ReturnRequest> findByStatus(ReturnStatus status, Pageable pageable);
}
