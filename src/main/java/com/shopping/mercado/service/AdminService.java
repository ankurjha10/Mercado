package com.shopping.mercado.service;

import com.shopping.mercado.dto.admin.SellerResponse;
import com.shopping.mercado.dto.admin.UserResponse;
import com.shopping.mercado.dto.order.OrderResponse;
import com.shopping.mercado.dto.order.ReturnDecisionRequest;
import com.shopping.mercado.dto.order.ReturnRequestResponse;
import com.shopping.mercado.entity.*;
import com.shopping.mercado.entity.enums.OrderStatus;
import com.shopping.mercado.entity.enums.PaymentStatus;
import com.shopping.mercado.entity.enums.ReturnStatus;
import com.shopping.mercado.entity.enums.UserRole;
import com.shopping.mercado.repository.*;
import com.shopping.mercado.util.OrderMapper;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserRepository userRepository;
    private final SellerRepository sellerRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final ReturnRequestRepository returnRequestRepository;
    private final CartItemRepository cartItemRepository;
    private final WishlistRepository wishlistRepository;
    private final ProductReviewRepository productReviewRepository;
    private final CloudinaryService cloudinaryService;
    private final OrderMapper orderMapper;

    public Page<SellerResponse> getAllSellers(Boolean verified, Pageable pageable) {
        Page<Seller> sellers = verified != null
                ? sellerRepository.findByIsVerified(verified, pageable)
                : sellerRepository.findAll(pageable);
        return sellers.map(this::toSellerResponse);
    }

    public SellerResponse getSellerById(UUID sellerId) {
        Seller seller = sellerRepository.findById(sellerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Seller not Found with Id: " + sellerId));
        return toSellerResponse(seller);
    }

    @Transactional
    public SellerResponse verifySeller(UUID sellerId) {
        Seller seller = sellerRepository.findById(sellerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Seller not Found with Id: " + sellerId));
        seller.setVerified(true);
        return toSellerResponse(sellerRepository.save(seller));
    }

    @Transactional
    public SellerResponse unverifySeller(UUID sellerId) {
        Seller seller = sellerRepository.findById(sellerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Seller not Found with Id: " + sellerId));
        seller.setVerified(false);
        return toSellerResponse(sellerRepository.save(seller));
    }

    public Page<UserResponse> getAllUsers(UserRole role, Boolean active, Pageable pageable) {
        Page<User> users;
        if (role != null && active != null) {
            users = userRepository.findByRoleAndIsActive(role, active, pageable);
        } else if (role != null) {
            users = userRepository.findByRole(role, pageable);
        } else if (active != null) {
            users = userRepository.findByIsActive(active, pageable);
        } else {
            users = userRepository.findAll(pageable);
        }
        return users.map(this::toUserResponse);
    }

    public UserResponse getUserById(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found: " + userId));
        return toUserResponse(user);
    }

    @Transactional
    public UserResponse updateUserStatus(UUID targetUserId, boolean active, UUID actingAdminId) {
        if (targetUserId.equals(actingAdminId) && !active) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Admin cannot deactivate their own account");
        }
        User user = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found: " + targetUserId));
        user.setActive(active);
        return toUserResponse(userRepository.save(user));
    }

    public Page<OrderResponse> getAllOrders(OrderStatus status, Pageable pageable) {
        Page<Orders> orders = status != null
                ? orderRepository.findByOrderStatus(status, pageable)
                : orderRepository.findAll(pageable);
        return orders.map(orderMapper::toOrderResponse);
    }

    public OrderResponse getOrderById(UUID orderId) {
        Orders order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found: " + orderId));
        return orderMapper.toOrderResponse(order);
    }

    public Page<ReturnRequestResponse> getAllReturnRequests(ReturnStatus status, Pageable pageable) {
        Page<ReturnRequest> requests = status != null
                ? returnRequestRepository.findByStatus(status, pageable)
                : returnRequestRepository.findAll(pageable);
        return requests.map(orderMapper::toReturnResponse);
    }

    @Transactional
    public ReturnRequestResponse processReturnRequest(UUID returnId, ReturnDecisionRequest request) {
        ReturnRequest returnRequest = returnRequestRepository.findById(returnId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Return request not found: " + returnId));

        if (returnRequest.getStatus() == ReturnStatus.REJECTED || returnRequest.getStatus() == ReturnStatus.REFUNDED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Return request is already finalized with status: " + returnRequest.getStatus());
        }

        ReturnStatus targetStatus = request.getStatus();
        if (targetStatus == ReturnStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot transition return request back to PENDING");
        }

        Orders order = returnRequest.getOrder();
        boolean alreadyReturned = order.getOrderStatus() == OrderStatus.RETURNED;

        if (targetStatus == ReturnStatus.APPROVED || targetStatus == ReturnStatus.REFUNDED) {
            if (!alreadyReturned) {
                for (OrderItems item : order.getOrderItems()) {
                    Product product = item.getProduct();
                    product.setStock(product.getStock() + item.getQuantity());
                    productRepository.save(product);
                    item.setOrderStatus(OrderStatus.RETURNED);
                }
                order.setOrderStatus(OrderStatus.RETURNED);
            }
            if (targetStatus == ReturnStatus.REFUNDED) {
                order.setPaymentStatus(PaymentStatus.REFUNDED);
            }
            orderRepository.save(order);
        }

        returnRequest.setStatus(targetStatus);
        returnRequest.setDecisionNote(request.getDecisionNote());
        returnRequest.setProcessedAt(LocalDateTime.now());

        return orderMapper.toReturnResponse(returnRequestRepository.save(returnRequest));
    }

    @Transactional
    @CacheEvict(value = "products", allEntries = true)
    public void deleteProduct(UUID productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not Found with Id: " + productId));

        cartItemRepository.deleteByProduct_Id(productId);
        wishlistRepository.deleteByProduct_Id(productId);
        productReviewRepository.deleteByProduct_Id(productId);

        if (product.getImage() != null) {
            for (ProductImages img : product.getImage()) {
                try {
                    cloudinaryService.delete(img.getPublicId());
                } catch (IOException ignored) {
                    // Best-effort remote image cleanup
                }
            }
        }

        productRepository.delete(product);
    }

    private UserResponse toUserResponse(User user) {
        return UserResponse.builder()
                .userId(user.getUserId())
                .name(user.getName())
                .username(user.getUsername())
                .email(user.getEmail())
                .phoneNumber(user.getPhoneNumber())
                .role(user.getRole().name())
                .isActive(user.isActive())
                .createdAt(user.getCreatedAt())
                .build();
    }

    private SellerResponse toSellerResponse(Seller seller) {
        return SellerResponse.builder()
                .sellerId(seller.getSellerId())
                .storeName(seller.getStoreName())
                .storeDescription(seller.getStoreDescription())
                .storeLogoUrl(seller.getStoreLogoUrl())
                .gstNumber(seller.getGstNumber())
                .isVerified(seller.isVerified())
                .phoneNumber(seller.getPhoneNumber())
                .ownerName(seller.getUser().getUsername())
                .ownerEmail(seller.getUser().getEmail())
                .build();
    }
}
