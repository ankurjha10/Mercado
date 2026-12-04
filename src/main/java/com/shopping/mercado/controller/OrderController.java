package com.shopping.mercado.controller;

import com.shopping.mercado.dto.order.CheckoutRequest;
import com.shopping.mercado.dto.order.OrderResponse;
import com.shopping.mercado.dto.order.ReturnOrderRequest;
import com.shopping.mercado.dto.order.ReturnRequestResponse;
import com.shopping.mercado.entity.UserPrincipal;
import com.shopping.mercado.service.OrderService;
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
@RequiredArgsConstructor
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    @PostMapping("/checkout")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<OrderResponse> checkout(
            @RequestBody @Valid CheckoutRequest request,
            @AuthenticationPrincipal UserPrincipal userDetails) {
        UUID customerId = userDetails.getUser().getUserId();
        OrderResponse orderResponse = orderService.placeOrder(customerId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(orderResponse);
    }

    @GetMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<Page<OrderResponse>> getMyOrders(
            @AuthenticationPrincipal UserPrincipal userDetails,
            @PageableDefault(size = 10, sort = "placedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        UUID customerId = userDetails.getUser().getUserId();
        return ResponseEntity.ok(orderService.getMyOrders(customerId, pageable));
    }

    @GetMapping("/{orderId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<OrderResponse> getOrderById(
            @PathVariable UUID orderId,
            @AuthenticationPrincipal UserPrincipal userDetails) {
        UUID customerId = userDetails.getUser().getUserId();
        return ResponseEntity.ok(orderService.getOrderById(orderId, customerId));
    }

    @DeleteMapping("/{orderId}/cancel")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<OrderResponse> cancelOrder(
            @PathVariable UUID orderId,
            @AuthenticationPrincipal UserPrincipal userDetails) {
        UUID customerId = userDetails.getUser().getUserId();
        return ResponseEntity.ok(orderService.cancelOrder(orderId, customerId));
    }

    @PostMapping("/{orderId}/return")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ReturnRequestResponse> requestReturn(
            @PathVariable UUID orderId,
            @RequestBody @Valid ReturnOrderRequest request,
            @AuthenticationPrincipal UserPrincipal userDetails) {
        UUID customerId = userDetails.getUser().getUserId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(orderService.requestReturn(orderId, customerId, request));
    }

    @GetMapping("/{orderId}/return")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ReturnRequestResponse> getReturnRequest(
            @PathVariable UUID orderId,
            @AuthenticationPrincipal UserPrincipal userDetails) {
        UUID customerId = userDetails.getUser().getUserId();
        return ResponseEntity.ok(orderService.getReturnRequest(orderId, customerId));
    }
}
