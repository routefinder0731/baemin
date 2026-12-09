package org.sy.baemin.menu.dto;

import org.sy.baemin.menu.domain.Menu;
import org.sy.baemin.menu.domain.MenuStatus;

public record MenuInfo(Long id, Long storeId, String name, int price, MenuStatus status) {

    public static MenuInfo from(Menu menu) {
        return new MenuInfo(menu.getId(), menu.getStoreId(), menu.getName(),
                menu.getPrice(), menu.getStatus());
    }

    public boolean isSoldOut() {
        return status == MenuStatus.SOLD_OUT;
    }
}
