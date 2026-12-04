package com.shopping.mercado.service;

import com.shopping.mercado.dto.order.CheckoutRequest;
import com.shopping.mercado.dto.order.OrderResponse;
import com.shopping.mercado.dto.order.ReturnOrderRequest;
import com.shopping.mercado.dto.order.ReturnRequestResponse;
import com.shopping.mercado.entity.*;
import com.shopping.mercado.entity.enums.OrderStatus;
import com.shopping.mercado.entity.enums.PaymentStatus;
import com.shopping.mercado.entity.enums.ReturnStatus;
import com.shopping.mercado.repository.*;
import com.shopping.mercado.util.OrderMapper;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final CartRepository cartRepository;
    private final AddressRepository addressRepository;
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final ReturnRequestRepository returnRequestRepository;
    private final OrderMapper orderMapper;

    @Transactional
    public OrderResponse placeOrder(UUID customerId, CheckoutRequest request) {
        Cart cart = cartRepository.findByUserId(customerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cart not found for user: " + customerId));

        List<CartItem> cartItemList = validateAndDeductStock(customerId, cart);

        Address address = addressRepository.findById(request.getAddressId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Address not found: " + request.getAddressId()));

        if (!address.getUser().getUserId().equals(customerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Use a valid address");
        }

        Orders orders = Orders.builder()
                .customer(cart.getCustomer())
                .shippingAddress(address)
                .paymentStatus(PaymentStatus.PENDING)
                .orderStatus(OrderStatus.PENDING)
                .build();

        List<OrderItems> orderItems = new ArrayList<>();
        for (CartItem cartItem : cartItemList) {
            Product product = cartItem.getProduct();
            OrderItems items = OrderItems.builder()
                    .order(orders)
                    .product(product)
                    .seller(product.getSeller())
                    .orderStatus(OrderStatus.PENDING)
                    .quantity(cartItem.getQuantity())
                    .priceAtPurchase(product.getPrice())
                    .build();
            orderItems.add(items);
        }

        BigDecimal total = orderItems.stream()
                .map(item -> item.getPriceAtPurchase().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        orders.setOrderItems(orderItems);
        orders.setTotalAmount(total);

        Orders placedOrder = orderRepository.save(orders);

        cart.getCartItems().clear();
        cartRepository.save(cart);

        return orderMapper.toOrderResponse(placedOrder);
    }

    public Page<OrderResponse> getMyOrders(UUID customerId, Pageable pageable) {
        return orderRepository.findByCustomer_UserId(customerId, pageable)
                .map(orderMapper::toOrderResponse);
    }

    public OrderResponse getOrderById(UUID orderId, UUID customerId) {
        Orders order = getOwnedOrder(orderId, customerId);
        return orderMapper.toOrderResponse(order);
    }

    @Transactional
    public OrderResponse cancelOrder(UUID orderId, UUID customerId) {
        Orders order = getOwnedOrder(orderId, customerId);

        if (order.getOrderStatus() != OrderStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only pending orders can be cancelled");
        }

        for (OrderItems item : order.getOrderItems()) {
            Product product = item.getProduct();
            product.setStock(product.getStock() + item.getQuantity());
            productRepository.save(product);
            item.setOrderStatus(OrderStatus.CANCELLED);
        }

        order.setOrderStatus(OrderStatus.CANCELLED);
        if (order.getPaymentStatus() == PaymentStatus.PENDING) {
            order.setPaymentStatus(PaymentStatus.CANCELLED);
        }
        Orders cancelledOrder = orderRepository.save(order);
        return orderMapper.toOrderResponse(cancelledOrder);
    }

    @Transactional
    public ReturnRequestResponse requestReturn(UUID orderId, UUID customerId, ReturnOrderRequest request) {
        Orders order = getOwnedOrder(orderId, customerId);

        if (order.getOrderStatus() != OrderStatus.DELIVERED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only delivered orders can be requested for return/refund");
        }

        if (returnRequestRepository.existsByOrder_OrderId(orderId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A return request already exists for this order");
        }

        ReturnRequest returnRequest = ReturnRequest.builder()
                .order(order)
                .customer(order.getCustomer())
                .reason(request.getReason().trim())
                .status(ReturnStatus.PENDING)
                .build();

        ReturnRequest saved = returnRequestRepository.save(returnRequest);
        return orderMapper.toReturnResponse(saved);
    }

    public ReturnRequestResponse getReturnRequest(UUID orderId, UUID customerId) {
        getOwnedOrder(orderId, customerId);
        ReturnRequest returnRequest = returnRequestRepository.findByOrder_OrderId(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No return request found for order: " + orderId));
        return orderMapper.toReturnResponse(returnRequest);
    }

    private Orders getOwnedOrder(UUID orderId, UUID customerId) {
        Orders order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found: " + orderId));

        if (!order.getCustomer().getUserId().equals(customerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied to this order");
        }
        return order;
    }

    private List<CartItem> validateAndDeductStock(UUID customerId, Cart cart) {
        List<CartItem> cartItemList = cart.getCartItems();

        if (cartItemList.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cart is empty for user: " + customerId);
        }

        for (CartItem cartItem : cartItemList) {
            Product product = cartItem.getProduct();
            if (product.getStock() < cartItem.getQuantity()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Insufficient stock for product: " + product.getName());
            }
            product.setStock(product.getStock() - cartItem.getQuantity());
            productRepository.save(product);
        }
        return cartItemList;
    }
}
