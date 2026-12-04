package com.shopping.mercado.util;

import com.shopping.mercado.dto.order.OrderItemResponse;
import com.shopping.mercado.dto.order.OrderResponse;
import com.shopping.mercado.dto.order.ReturnRequestResponse;
import com.shopping.mercado.entity.Address;
import com.shopping.mercado.entity.Orders;
import com.shopping.mercado.entity.ProductImages;
import com.shopping.mercado.entity.ReturnRequest;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
public class OrderMapper {

    public OrderResponse toOrderResponse(Orders order) {
        OrderResponse response = new OrderResponse();
        response.setOrderId(order.getOrderId());
        response.setCustomerId(order.getCustomer().getUserId());
        response.setOrderStatus(order.getOrderStatus().name());
        response.setPaymentStatus(order.getPaymentStatus().name());
        response.setTotalAmount(order.getTotalAmount());
        response.setPlacedAt(order.getPlacedAt());

        Address addr = order.getShippingAddress();
        String formattedAddress = Stream.of(
                        addr.getAddressLine1(),
                        addr.getAddressLine2(),
                        addr.getCity(),
                        addr.getState(),
                        addr.getPostalCode(),
                        addr.getCountry())
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.joining(", "));
        response.setShippingAddress(formattedAddress);

        response.setOrderItems(order.getOrderItems().stream().map(item -> {
            OrderItemResponse itemResponse = new OrderItemResponse();
            itemResponse.setProductId(item.getProduct().getId());
            itemResponse.setProductName(item.getProduct().getName());
            if (item.getProduct().getImage() != null && !item.getProduct().getImage().isEmpty()) {
                String primaryUrl = item.getProduct().getImage().stream()
                        .filter(img -> Boolean.TRUE.equals(img.getIsPrimary()))
                        .map(ProductImages::getImageUrl)
                        .findFirst()
                        .orElse(item.getProduct().getImage().get(0).getImageUrl());
                itemResponse.setProductImage(primaryUrl);
            }
            if (item.getSeller() != null) {
                itemResponse.setSellerId(item.getSeller().getSellerId());
            }
            if (item.getOrderStatus() != null) {
                itemResponse.setOrderStatus(item.getOrderStatus().name());
            }
            itemResponse.setQuantity(item.getQuantity());
            itemResponse.setPriceAtPurchase(item.getPriceAtPurchase());
            itemResponse.setSubtotal(item.getPriceAtPurchase().multiply(BigDecimal.valueOf(item.getQuantity())));
            return itemResponse;
        }).toList());
        return response;
    }

    public ReturnRequestResponse toReturnResponse(ReturnRequest returnRequest) {
        return ReturnRequestResponse.builder()
                .returnId(returnRequest.getReturnId())
                .orderId(returnRequest.getOrder().getOrderId())
                .customerId(returnRequest.getCustomer().getUserId())
                .reason(returnRequest.getReason())
                .status(returnRequest.getStatus())
                .decisionNote(returnRequest.getDecisionNote())
                .requestedAt(returnRequest.getRequestedAt())
                .processedAt(returnRequest.getProcessedAt())
                .build();
    }
}
