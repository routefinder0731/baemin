package org.sy.delivery.cart.dto;

import org.sy.delivery.menu.domain.MenuStatus;

public record CartItemResponse(
        String menuId,
        String name,
        int price,         // 메뉴의 현재 가격
        int quantity,
        int lineTotal,     // price × quantity
        MenuStatus status  // 담은 뒤 품절됐는지 보여 주려고
) {
}