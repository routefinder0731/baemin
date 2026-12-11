package org.sy.delivery.cart.dto;

import org.sy.delivery.cart.domain.CartItem;

public record CartItemInfo(Long menuId, Long storeId, int quantity) {

    public static CartItemInfo from(CartItem cartItem) {
        return new CartItemInfo(cartItem.getMenuId(), cartItem.getStoreId(), cartItem.getQuantity());
    }

}