package org.sy.baemin.order.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.sy.baemin.auth.jwt.AuthUser;
import org.sy.baemin.order.dto.OrderCreateRequest;
import org.sy.baemin.order.dto.OrderResponse;
import org.sy.baemin.order.service.OrderService;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse createOrder(@AuthenticationPrincipal AuthUser authUser,
                                     @Valid @RequestBody OrderCreateRequest request) {
        return orderService.create(authUser.userId(), request);
    }

    @GetMapping("/{orderId}")
    public OrderResponse getOrder(@AuthenticationPrincipal AuthUser authUser,
                                  @PathVariable Long orderId) {
        return orderService.getOrder(authUser.userId(), orderId);
    }

}
