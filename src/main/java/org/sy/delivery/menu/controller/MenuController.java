package org.sy.delivery.menu.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.sy.delivery.menu.dto.MenuResponse;
import org.sy.delivery.menu.service.MenuService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/stores/{storeId}/menus")
@RequiredArgsConstructor
public class MenuController {

    private final MenuService menuService;

    // 가게의 메뉴 목록 (로그인한 누구나, 품절 메뉴 포함)
    @GetMapping
    public List<MenuResponse> getMenus(@PathVariable Long storeId) {
        return menuService.getMenus(storeId);
    }
}
