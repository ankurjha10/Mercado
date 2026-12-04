package com.shopping.mercado.service;

import com.shopping.mercado.dto.cart.AddToCartRequest;
import com.shopping.mercado.dto.cart.CartItemResponse;
import com.shopping.mercado.dto.cart.CartResponse;
import com.shopping.mercado.dto.cart.UpdateCartItemRequest;
import com.shopping.mercado.dto.product.ProductListResponse;
import com.shopping.mercado.entity.Cart;
import com.shopping.mercado.entity.CartItem;
import com.shopping.mercado.entity.Product;
import com.shopping.mercado.entity.ProductImages;
import com.shopping.mercado.entity.User;
import com.shopping.mercado.repository.CartItemRepository;
import com.shopping.mercado.repository.CartRepository;
import com.shopping.mercado.repository.ProductRepository;
import com.shopping.mercado.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;

    @Transactional
    public CartResponse getCart(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        Cart cart = cartRepository.findByUserId(user.getUserId())
                .orElseGet(() -> {
                    Cart newCart = new Cart();
                    newCart.setCustomer(user);
                    return cartRepository.save(newCart);
                });

        return mapToCartResponse(cart);
    }

    @Transactional
    public CartResponse addToCart(UUID userId, AddToCartRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));

        Cart cart = cartRepository.findByUserId(user.getUserId())
                .orElseGet(() -> {
                    Cart newCart = new Cart();
                    newCart.setCustomer(user);
                    return cartRepository.save(newCart);
                });

        CartItem existingItem = cart.getCartItems().stream()
                .filter(item -> item.getProduct().getId().equals(product.getId()))
                .findFirst()
                .orElse(null);

        int targetQuantity = (existingItem != null ? existingItem.getQuantity() : 0) + request.getQuantity();
        if (product.getStock() < targetQuantity) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Insufficient stock for product: " + product.getName());
        }

        if (existingItem != null) {
            existingItem.setQuantity(targetQuantity);
        } else {
            CartItem cartItem = new CartItem();
            cartItem.setCart(cart);
            cartItem.setProduct(product);
            cartItem.setQuantity(request.getQuantity());
            cart.getCartItems().add(cartItem);
        }

        cart = cartRepository.save(cart);
        return mapToCartResponse(cart);
    }

    @Transactional
    public CartResponse updateCartItemQuantity(UUID userId, UUID cartItemId, UpdateCartItemRequest request) {
        CartItem cartItem = cartItemRepository.findById(cartItemId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cart item not found"));

        if (!cartItem.getCart().getCustomer().getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have access to this cart item");
        }

        if (cartItem.getProduct().getStock() < request.getQuantity()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Insufficient stock for product: " + cartItem.getProduct().getName());
        }

        cartItem.setQuantity(request.getQuantity());
        cartItemRepository.save(cartItem);

        return mapToCartResponse(cartItem.getCart());
    }

    @Transactional
    public CartResponse removeFromCart(UUID userId, UUID cartItemId) {
        CartItem cartItem = cartItemRepository.findById(cartItemId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cart item not found"));

        if (!cartItem.getCart().getCustomer().getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have access to this cart item");
        }

        Cart cart = cartItem.getCart();
        cart.getCartItems().remove(cartItem);
        cart = cartRepository.save(cart);

        return mapToCartResponse(cart);
    }

    @Transactional
    public CartResponse clearCart(UUID userId) {
        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cart not found"));

        cart.getCartItems().clear();
        Cart updatedCart = cartRepository.save(cart);

        return mapToCartResponse(updatedCart);
    }

    private CartResponse mapToCartResponse(Cart cart) {
        CartResponse response = new CartResponse();
        response.setCartId(cart.getCartId());
        response.setUserId(cart.getCustomer().getUserId());
        if (cart.getCartItems() != null) {
            response.setCartItems(cart.getCartItems().stream()
                    .map(this::mapToCartItemResponse)
                    .toList());
        } else {
            response.setCartItems(new ArrayList<>());
        }
        return response;
    }

    private CartItemResponse mapToCartItemResponse(CartItem cartItem) {
        CartItemResponse response = new CartItemResponse();
        response.setCartItemId(cartItem.getCartItemId());
        response.setQuantity(cartItem.getQuantity());

        ProductListResponse productResponse = new ProductListResponse();
        Product product = cartItem.getProduct();
        productResponse.setProductId(product.getId());
        productResponse.setProductName(product.getName());
        productResponse.setProductPrice(product.getPrice());
        productResponse.setProductCategory(product.getCategory().getCategoryName());
        if (product.getImage() != null && !product.getImage().isEmpty()) {
            String primaryUrl = product.getImage().stream()
                    .filter(img -> Boolean.TRUE.equals(img.getIsPrimary()))
                    .map(ProductImages::getImageUrl)
                    .findFirst()
                    .orElse(product.getImage().get(0).getImageUrl());
            productResponse.setProductImage(primaryUrl);
        }

        response.setProduct(productResponse);
        return response;
    }
}
