package org.sy.baemin.menu.dto;

import org.sy.baemin.menu.domain.Menu;
import org.sy.baemin.menu.domain.MenuStatus;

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
