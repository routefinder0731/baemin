package org.sy.delivery.store.dto;

import org.sy.delivery.store.domain.Store;
import org.sy.delivery.store.domain.StoreStatus;

import java.util.Set;

public record StoreInfo(
        Long id,
        StoreStatus status,
        int minOrderAmount,
        int deliveryFee,
        Set<String> deliveryDongCodes
) {
    public static StoreInfo from(Store store) {
        return new StoreInfo(
                store.getId(),
                store.getStatus(),
                store.getMinOrderAmount(),
                store.getDeliveryFee(),
                Set.copyOf(store.getDeliveryDongCodes())
        );
    }

    public boolean isOpen() {
        return status == StoreStatus.OPEN;
    }

    public boolean deliversTo(String dongCode) {
        return deliveryDongCodes.contains(dongCode);
    }

}
