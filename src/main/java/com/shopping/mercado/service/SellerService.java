package com.shopping.mercado.service;

import com.shopping.mercado.dto.order.OrderResponse;
import com.shopping.mercado.dto.order.OrderStatusUpdateRequest;
import com.shopping.mercado.dto.seller.SellerProfileRequest;
import com.shopping.mercado.dto.seller.SellerProfileResponse;
import com.shopping.mercado.entity.OrderItems;
import com.shopping.mercado.entity.Orders;
import com.shopping.mercado.entity.Seller;
import com.shopping.mercado.entity.User;
import com.shopping.mercado.entity.enums.OrderStatus;
import com.shopping.mercado.repository.OrderRepository;
import com.shopping.mercado.repository.SellerRepository;
import com.shopping.mercado.repository.UserRepository;
import com.shopping.mercado.util.OrderMapper;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SellerService {

    private final SellerRepository sellerRepository;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;


    @Transactional
    public SellerProfileResponse createSeller(SellerProfileRequest request, UUID userId) {
        var existingOpt = sellerRepository.findByUserUserId(userId);
        if (existingOpt.isPresent()) {
            Seller existing = existingOpt.get();
            // Allow completing the auto-created placeholder profile once (when gstNumber is not yet set)
            if (existing.getGstNumber() != null) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Seller Profile already exists");
            }
            if (sellerRepository.existsByStoreNameAndSellerIdNot(request.getStoreName(), existing.getSellerId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Store name already exists");
            }
            if (sellerRepository.existsByGstNumberAndSellerIdNot(request.getGstNumber(), existing.getSellerId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "GST already exists");
            }
            existing.setStoreName(request.getStoreName());
            existing.setStoreDescription(request.getStoreDescription());
            existing.setStoreLogoUrl(request.getStoreLogoUrl());
            existing.setPhoneNumber(request.getPhoneNumber());
            existing.setGstNumber(request.getGstNumber());
            Seller savedSeller = sellerRepository.save(existing);
            return toProfileResponse(savedSeller);
        }

        if (sellerRepository.findByStoreName(request.getStoreName()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Store name already exists");
        }

        if (sellerRepository.findByGstNumber(request.getGstNumber()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "GST already exists");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        Seller seller = Seller.builder()
                .user(user)
                .storeName(request.getStoreName())
                .storeDescription(request.getStoreDescription())
                .storeLogoUrl(request.getStoreLogoUrl())
                .phoneNumber(request.getPhoneNumber())
                .gstNumber(request.getGstNumber())
                .isVerified(false)
                .build();

        Seller savedSeller = sellerRepository.save(seller);
        return toProfileResponse(savedSeller);
    }

    public SellerProfileResponse getSellerProfile(UUID userId) {
        Seller seller = sellerRepository.findByUserUserId(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Seller profile not found"));
        return toProfileResponse(seller);
    }

    private SellerProfileResponse toProfileResponse(Seller seller) {
        SellerProfileResponse response = new SellerProfileResponse();
        response.setSellerId(seller.getSellerId());
        response.setStoreName(seller.getStoreName());
        response.setStoreLogoUrl(seller.getStoreLogoUrl());
        response.setStoreDescription(seller.getStoreDescription());
        response.setPhoneNumber(seller.getPhoneNumber());
        response.setGstNumber(seller.getGstNumber());
        response.setVerified(seller.isVerified());
        return response;
    }

    @Transactional
    public SellerProfileResponse updateSellerProfile(UUID userId, SellerProfileRequest request) {
        Seller seller = sellerRepository.findByUserUserId(userId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Seller not found"));

        if (sellerRepository.existsByStoreNameAndSellerIdNot(request.getStoreName(), seller.getSellerId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Store name already exists");
        }

        if (sellerRepository.existsByGstNumberAndSellerIdNot(request.getGstNumber(), seller.getSellerId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "GST number already exists");
        }

        seller.setStoreName(request.getStoreName());
        seller.setStoreLogoUrl(request.getStoreLogoUrl());
        seller.setStoreDescription(request.getStoreDescription());
        seller.setPhoneNumber(request.getPhoneNumber());
        seller.setGstNumber(request.getGstNumber());

        return new SellerProfileResponse(
                seller.getSellerId(),
                seller.getStoreName(),
                seller.getStoreDescription(),
                seller.getStoreLogoUrl(),
                seller.getPhoneNumber(),
                seller.getGstNumber(),
                seller.isVerified()
        );
    }

    public Page<OrderResponse> getMyOrders(UUID userId, Pageable pageable) {
        Seller seller = sellerRepository.findByUserUserId(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Seller not found"));

        if (!seller.isVerified()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Seller not verified");
        }

        return orderRepository.findDistinctByOrderItems_Seller_SellerId(seller.getSellerId(), pageable)
                .map(orderMapper::toOrderResponse);
    }

    @Transactional
    public OrderResponse updateOrderStatus(UUID userId, UUID orderId, OrderStatusUpdateRequest request) {
        Seller seller = sellerRepository.findByUserUserId(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Seller not found"));

        if (!seller.isVerified()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Seller not verified");
        }

        Orders order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found: " + orderId));

        if (order.getOrderStatus() == OrderStatus.CANCELLED || order.getOrderStatus() == OrderStatus.RETURNED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cannot update status of a cancelled or returned order");
        }

        List<OrderItems> sellerItems = order.getOrderItems().stream()
                .filter(item -> item.getSeller() != null && item.getSeller().getSellerId().equals(seller.getSellerId()))
                .toList();

        if (sellerItems.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You don't have access to this order");
        }

        sellerItems.forEach(item -> item.setOrderStatus(request.getOrderStatus()));

        // Recompute overall order status based on all items in the order
        order.setOrderStatus(computeOrderStatus(order.getOrderItems()));

        Orders updatedOrder = orderRepository.save(order);
        return orderMapper.toOrderResponse(updatedOrder);
    }

    private OrderStatus computeOrderStatus(List<OrderItems> items) {
        if (items.stream().allMatch(i -> i.getOrderStatus() == OrderStatus.CANCELLED)) {
            return OrderStatus.CANCELLED;
        }
        if (items.stream().allMatch(i -> i.getOrderStatus() == OrderStatus.RETURNED)) {
            return OrderStatus.RETURNED;
        }
        if (items.stream().allMatch(i -> i.getOrderStatus() == OrderStatus.DELIVERED)) {
            return OrderStatus.DELIVERED;
        }
        if (items.stream().allMatch(i -> i.getOrderStatus() == OrderStatus.SHIPPED
                || i.getOrderStatus() == OrderStatus.DELIVERED)) {
            return OrderStatus.SHIPPED;
        }
        if (items.stream().anyMatch(i -> i.getOrderStatus() == OrderStatus.PROCESSING
                || i.getOrderStatus() == OrderStatus.SHIPPED
                || i.getOrderStatus() == OrderStatus.DELIVERED)) {
            return OrderStatus.PROCESSING;
        }
        return OrderStatus.PENDING;
    }
}