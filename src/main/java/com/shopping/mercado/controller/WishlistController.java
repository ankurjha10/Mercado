package com.shopping.mercado.controller;

import com.shopping.mercado.dto.cart.CartResponse;
import com.shopping.mercado.dto.wishlist.WishlistItemResponse;
import com.shopping.mercado.entity.UserPrincipal;
import com.shopping.mercado.service.WishlistService;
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
@RequestMapping("/api/wishlist")
@RequiredArgsConstructor
public class WishlistController {

    private final WishlistService wishlistService;

    @GetMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<Page<WishlistItemResponse>> getMyWishlist(
            @AuthenticationPrincipal UserPrincipal userPrincipal,
            @PageableDefault(size = 12, sort = "addedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(wishlistService.getMyWishlist(userPrincipal.getUser().getUserId(), pageable));
    }

    @PostMapping("/{productId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<WishlistItemResponse> addToWishlist(
            @PathVariable UUID productId,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(wishlistService.addToWishlist(userPrincipal.getUser().getUserId(), productId));
    }

    @PostMapping("/{productId}/move-to-cart")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<CartResponse> moveToCart(
            @PathVariable UUID productId,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseEntity.ok(wishlistService.moveToCart(userPrincipal.getUser().getUserId(), productId));
    }

    @DeleteMapping("/{productId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<Void> removeFromWishlist(
            @PathVariable UUID productId,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        wishlistService.removeFromWishlist(userPrincipal.getUser().getUserId(), productId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<Void> clearWishlist(@AuthenticationPrincipal UserPrincipal userPrincipal) {
        wishlistService.clearWishlist(userPrincipal.getUser().getUserId());
        return ResponseEntity.noContent().build();
    }
}
