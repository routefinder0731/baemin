package org.sy.delivery.menu.dto;

import org.sy.delivery.menu.domain.Menu;
import org.sy.delivery.menu.domain.MenuStatus;

public record MenuResponse(
        String id,
        String storeId,
        String name,
        int price,
        int stock,
        MenuStatus status
) {
    public static MenuResponse from(Menu menu) {
        return new MenuResponse(
                menu.getId().toString(),
                menu.getStoreId().toString(),
                menu.getName(),
                menu.getPrice(),
                menu.getStock(),
                menu.getStatus()
        );
    }
}
