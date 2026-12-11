package org.sy.delivery.order.dto;

import org.sy.delivery.order.domain.Order;
import org.sy.delivery.order.domain.OrderItem;
import org.sy.delivery.order.domain.OrderStatus;

import java.time.Instant;
import java.util.List;

public record OrderResponse(
        String id,
        String storeId,
        OrderStatus status,
        List<OrderItemResponse> items,
        int totalAmount,
        int deliveryFee,
        int paymentAmount,
        String address,
        Instant orderedAt
) {
    public static OrderResponse of(Order order, List<OrderItem> items) {
        return new OrderResponse(
                order.getId().toString(),
                order.getStoreId().toString(),
                order.getStatus(),
                items.stream().map(OrderItemResponse::from).toList(),
                order.getTotalAmount(),
                order.getDeliveryFee(),
                order.getPaymentAmount(),
                order.getAddress(),
                order.getOrderedAt()
        );
    }
}
