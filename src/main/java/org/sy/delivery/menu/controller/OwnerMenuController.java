package org.sy.delivery.menu.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.sy.delivery.auth.jwt.AuthUser;
import org.sy.delivery.menu.dto.MenuCreateRequest;
import org.sy.delivery.menu.dto.MenuResponse;
import org.sy.delivery.menu.dto.MenuStatusRequest;
import org.sy.delivery.menu.dto.MenuUpdateRequest;
import org.sy.delivery.menu.service.MenuService;

@RestController
@RequestMapping("/api/v1/owner/stores/{storeId}/menus")
@RequiredArgsConstructor
public class OwnerMenuController {

    private final MenuService menuService;
    // 메뉴를 등록한다 (재고가 없으면 품절로 시작)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MenuResponse register(@AuthenticationPrincipal AuthUser authUser,
                                 @PathVariable Long storeId,
                                 @Valid @RequestBody MenuCreateRequest request) {
        return menuService.register(authUser.userId(), storeId, request);
    }

    // 메뉴의 이름·가격·재고를 수정한다
    @PatchMapping("/{menuId}")
    public MenuResponse update(@AuthenticationPrincipal AuthUser authUser,
                                @PathVariable Long storeId,
                                @PathVariable Long menuId,
                                @Valid @RequestBody MenuUpdateRequest request) {
        return menuService.update(authUser.userId(), storeId, menuId, request);
    }

    // 판매 상태를 변경한다 (ON_SALE <-> SOLD_OUT)
    @PatchMapping("/{menuId}/status")
    public MenuResponse changeStatus(@AuthenticationPrincipal AuthUser authUser,
                                      @PathVariable Long storeId,
                                      @PathVariable Long menuId,
                                      @Valid @RequestBody MenuStatusRequest request) {
        return menuService.changeStatus(authUser.userId(), storeId, menuId, request);
    }

}
