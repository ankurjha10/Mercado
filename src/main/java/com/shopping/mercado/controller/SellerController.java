package com.shopping.mercado.controller;

import com.shopping.mercado.dto.order.OrderResponse;
import com.shopping.mercado.dto.order.OrderStatusUpdateRequest;
import com.shopping.mercado.dto.product.ProductListResponse;
import com.shopping.mercado.dto.seller.SellerProfileRequest;
import com.shopping.mercado.dto.seller.SellerProfileResponse;
import com.shopping.mercado.entity.UserPrincipal;
import com.shopping.mercado.service.ProductService;
import com.shopping.mercado.service.SellerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/seller")
@RequiredArgsConstructor
public class SellerController {

    private final SellerService sellerService;
    private final ProductService productService;

    @PostMapping("/profile")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<SellerProfileResponse> createSellerProfile(
            @RequestBody @Valid SellerProfileRequest sellerProfileRequest,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        UUID userId = userPrincipal.getUser().getUserId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(sellerService.createSeller(sellerProfileRequest, userId));
    }

    @GetMapping("/profile")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<SellerProfileResponse> getSellerProfile(
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        UUID userId = userPrincipal.getUser().getUserId();
        return ResponseEntity.ok(sellerService.getSellerProfile(userId));
    }

    @PutMapping("/profile")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<SellerProfileResponse> updateSellerProfile(
            @RequestBody @Valid SellerProfileRequest sellerProfileRequest,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        UUID userId = userPrincipal.getUser().getUserId();
        return ResponseEntity.ok(sellerService.updateSellerProfile(userId, sellerProfileRequest));
    }

    @GetMapping("/products")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<Page<ProductListResponse>> getMyProducts(
            @AuthenticationPrincipal UserPrincipal userPrincipal,
            @PageableDefault(size = 12, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        UUID userId = userPrincipal.getUser().getUserId();
        return ResponseEntity.ok(productService.getProductsBySellerUser(userId, pageable));
    }

    @GetMapping("/orders")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<Page<OrderResponse>> getMyOrders(
            @AuthenticationPrincipal UserPrincipal userPrincipal,
            @PageableDefault(size = 10, sort = "placedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        UUID userId = userPrincipal.getUser().getUserId();
        return ResponseEntity.ok(sellerService.getMyOrders(userId, pageable));
    }

    @PatchMapping("/orders/{orderId}/status")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<OrderResponse> updateOrderStatus(
            @PathVariable UUID orderId,
            @RequestBody @Valid OrderStatusUpdateRequest request,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        UUID userId = userPrincipal.getUser().getUserId();
        return ResponseEntity.ok(sellerService.updateOrderStatus(userId, orderId, request));
    }
}
