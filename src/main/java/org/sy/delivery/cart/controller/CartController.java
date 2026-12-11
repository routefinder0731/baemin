package org.sy.delivery.cart.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.sy.delivery.auth.jwt.AuthUser;
import org.sy.delivery.cart.dto.CartItemAddRequest;
import org.sy.delivery.cart.dto.CartQuantityRequest;
import org.sy.delivery.cart.dto.CartResponse;
import org.sy.delivery.cart.service.CartService;

@RestController
@RequestMapping("/api/v1/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    // 카트 조회
    @GetMapping
    public CartResponse getCart(@AuthenticationPrincipal AuthUser authUser) {
        return cartService.getCart(authUser.userId());
    }

    // 카트에 메뉴 추가
    @PostMapping("/items")
    public CartResponse addItem(@AuthenticationPrincipal AuthUser authUser,
                                @Valid @RequestBody CartItemAddRequest request) {
        return cartService.addItem(authUser.userId(), request);
    }

    // 메뉴 수량 변경
    @PatchMapping("/items/{menuId}")
    public CartResponse changeQuantity(@AuthenticationPrincipal AuthUser authUser,
                                       @PathVariable Long menuId,
                                       @Valid @RequestBody CartQuantityRequest request) {
        return cartService.changeQuantity(authUser.userId(), menuId, request);
    }

    // 메뉴 제거
    @DeleteMapping("/items/{menuId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeItem(@AuthenticationPrincipal AuthUser authUser,
                           @PathVariable Long menuId) {
        cartService.removeItem(authUser.userId(), menuId);
    }

    // 카트 비우기
    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clear(@AuthenticationPrincipal AuthUser authUser) {
        cartService.clear(authUser.userId());
    }
}
