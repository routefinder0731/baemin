package org.sy.delivery.store.dto;

import org.sy.delivery.store.domain.Store;
import org.sy.delivery.store.domain.StoreCategory;
import org.sy.delivery.store.domain.StoreStatus;

public record StoreResponse(
        String id,
        String name,
        StoreCategory category,
        StoreStatus status,
        int minOrderAmount,
        int deliveryFee
) {
    public static StoreResponse from(Store store) {
        return new StoreResponse(
                store.getId().toString(),
                store.getName(),
                store.getCategory(),
                store.getStatus(),
                store.getMinOrderAmount(),
                store.getDeliveryFee()
        );
    }
}
