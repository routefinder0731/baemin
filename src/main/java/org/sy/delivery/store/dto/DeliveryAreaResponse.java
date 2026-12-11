package org.sy.delivery.store.dto;

import org.sy.delivery.store.domain.Store;

import java.util.List;

public record DeliveryAreaResponse(String storeId, List<String> dongCodes) {
    public static DeliveryAreaResponse from(Store store) {
        return new DeliveryAreaResponse(
                store.getId().toString(),
                store.getDeliveryDongCodes().stream().sorted().toList());
    }
}
