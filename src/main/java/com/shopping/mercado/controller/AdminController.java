package com.shopping.mercado.controller;

import com.shopping.mercado.dto.admin.SellerResponse;
import com.shopping.mercado.dto.admin.UserResponse;
import com.shopping.mercado.dto.order.OrderResponse;
import com.shopping.mercado.dto.order.ReturnDecisionRequest;
import com.shopping.mercado.dto.order.ReturnRequestResponse;
import com.shopping.mercado.entity.UserPrincipal;
import com.shopping.mercado.entity.enums.OrderStatus;
import com.shopping.mercado.entity.enums.ReturnStatus;
import com.shopping.mercado.entity.enums.UserRole;
import com.shopping.mercado.service.AdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/sellers")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<SellerResponse>> getAllSellers(
            @RequestParam(required = false) Boolean verified,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(adminService.getAllSellers(verified, pageable));
    }

    @GetMapping("/sellers/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SellerResponse> getSellerById(@PathVariable UUID id) {
        return ResponseEntity.ok(adminService.getSellerById(id));
    }

    @PatchMapping("/sellers/{id}/verify")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SellerResponse> verifySeller(@PathVariable UUID id) {
        return ResponseEntity.ok(adminService.verifySeller(id));
    }

    @PatchMapping("/sellers/{id}/unverify")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SellerResponse> unverifySeller(@PathVariable UUID id) {
        return ResponseEntity.ok(adminService.unverifySeller(id));
    }

    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<UserResponse>> getAllUsers(
            @RequestParam(required = false) UserRole role,
            @RequestParam(required = false) Boolean active,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(adminService.getAllUsers(role, active, pageable));
    }

    @GetMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserResponse> getUserById(@PathVariable UUID id) {
        return ResponseEntity.ok(adminService.getUserById(id));
    }

    @PatchMapping("/users/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserResponse> updateUserStatus(
            @PathVariable UUID id,
            @RequestParam boolean active,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseEntity.ok(
                adminService.updateUserStatus(id, active, userPrincipal.getUser().getUserId()));
    }

    @GetMapping("/orders")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<OrderResponse>> getAllOrders(
            @RequestParam(required = false) OrderStatus status,
            @PageableDefault(size = 20, sort = "placedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(adminService.getAllOrders(status, pageable));
    }

    @GetMapping("/orders/{orderId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<OrderResponse> getOrderById(@PathVariable UUID orderId) {
        return ResponseEntity.ok(adminService.getOrderById(orderId));
    }

    @GetMapping("/returns")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<ReturnRequestResponse>> getAllReturnRequests(
            @RequestParam(required = false) ReturnStatus status,
            @PageableDefault(size = 20, sort = "requestedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(adminService.getAllReturnRequests(status, pageable));
    }

    @PatchMapping("/returns/{returnId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ReturnRequestResponse> processReturnRequest(
            @PathVariable UUID returnId,
            @RequestBody @Valid ReturnDecisionRequest request) {
        return ResponseEntity.ok(adminService.processReturnRequest(returnId, request));
    }

    @DeleteMapping("/products/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteProduct(@PathVariable UUID id) {
        adminService.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }
}
