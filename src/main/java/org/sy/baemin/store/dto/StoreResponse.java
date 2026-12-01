package org.sy.baemin.store.dto;

import org.sy.baemin.store.domain.Store;
import org.sy.baemin.store.domain.StoreCategory;
import org.sy.baemin.store.domain.StoreStatus;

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
