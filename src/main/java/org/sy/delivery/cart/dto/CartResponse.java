package org.sy.delivery.cart.dto;

import java.util.List;

public record CartResponse(
        String storeId,    // 비어 있으면 null
        List<CartItemResponse> items,
        int totalPrice     // lineTotal의 합
) {
}