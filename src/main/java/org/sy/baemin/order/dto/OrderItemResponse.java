package org.sy.baemin.order.dto;

import org.sy.baemin.order.domain.OrderItem;

public record OrderItemResponse(
        String menuId,
        String menuName,
        int unitPrice,
        int quantity,
        int lineTotal

) {
    public static OrderItemResponse from(OrderItem orderItem) {
        return new OrderItemResponse(
                orderItem.getMenuId().toString(),
                orderItem.getMenuName(),
                orderItem.getUnitPrice(),
                orderItem.getQuantity(),
                orderItem.getLineTotal()
        );
    }
}
