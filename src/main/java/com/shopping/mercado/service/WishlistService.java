package com.shopping.mercado.service;

import com.shopping.mercado.dto.cart.AddToCartRequest;
import com.shopping.mercado.dto.cart.CartResponse;
import com.shopping.mercado.dto.wishlist.WishlistItemResponse;
import com.shopping.mercado.entity.Product;
import com.shopping.mercado.entity.User;
import com.shopping.mercado.entity.WishlistItem;
import com.shopping.mercado.repository.ProductRepository;
import com.shopping.mercado.repository.UserRepository;
import com.shopping.mercado.repository.WishlistRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WishlistService {

    private final WishlistRepository wishlistRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final ProductService productService;
    private final CartService cartService;

    public Page<WishlistItemResponse> getMyWishlist(UUID userId, Pageable pageable) {
        return wishlistRepository.findByCustomer_UserId(userId, pageable)
                .map(this::toResponse);
    }

    @Transactional
    public WishlistItemResponse addToWishlist(UUID userId, UUID productId) {
        if (wishlistRepository.existsByCustomer_UserIdAndProduct_Id(userId, productId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Product is already in your wishlist");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found with id: " + productId));

        WishlistItem item = WishlistItem.builder()
                .customer(user)
                .product(product)
                .build();

        return toResponse(wishlistRepository.save(item));
    }

    @Transactional
    public void removeFromWishlist(UUID userId, UUID productId) {
        WishlistItem item = wishlistRepository.findByCustomer_UserIdAndProduct_Id(userId, productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found in wishlist"));
        wishlistRepository.delete(item);
    }

    @Transactional
    public CartResponse moveToCart(UUID userId, UUID productId) {
        WishlistItem item = wishlistRepository.findByCustomer_UserIdAndProduct_Id(userId, productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found in wishlist"));

        AddToCartRequest cartReq = new AddToCartRequest();
        cartReq.setProductId(productId);
        cartReq.setQuantity(1);
        CartResponse cart = cartService.addToCart(userId, cartReq);

        wishlistRepository.delete(item);
        return cart;
    }

    @Transactional
    public void clearWishlist(UUID userId) {
        wishlistRepository.deleteByCustomer_UserId(userId);
    }

    private WishlistItemResponse toResponse(WishlistItem item) {
        return WishlistItemResponse.builder()
                .wishlistItemId(item.getWishlistItemId())
                .addedAt(item.getAddedAt())
                .product(productService.toListResponse(item.getProduct()))
                .build();
    }
}
