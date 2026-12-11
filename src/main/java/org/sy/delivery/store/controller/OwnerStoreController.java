package org.sy.delivery.store.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.sy.delivery.auth.jwt.AuthUser;
import org.sy.delivery.store.dto.DeliveryAreaRequest;
import org.sy.delivery.store.dto.DeliveryAreaResponse;
import org.sy.delivery.store.dto.StoreCreateRequest;
import org.sy.delivery.store.dto.StoreResponse;
import org.sy.delivery.store.dto.StoreStatusRequest;
import org.sy.delivery.store.dto.StoreUpdateRequest;
import org.sy.delivery.store.service.StoreService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/owner/stores")
@RequiredArgsConstructor
public class OwnerStoreController {

    private final StoreService storeService;

    // POST ->  201, register
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StoreResponse register(@AuthenticationPrincipal AuthUser authUser,
                                  @Valid @RequestBody StoreCreateRequest request) {
        return storeService.register(authUser.userId(), request);
    }

    // GET  ->  200, getMyStores
    @GetMapping
    public List<StoreResponse> getMyStores(@AuthenticationPrincipal AuthUser authUser) {
        return storeService.getMyStores(authUser.userId());
    }

    @PatchMapping("/{storeId}")
    public StoreResponse update(@AuthenticationPrincipal AuthUser authUser,
                                @PathVariable Long storeId,
                                @Valid @RequestBody StoreUpdateRequest request) {
        return storeService.update(authUser.userId(), storeId, request);
    }

    @PatchMapping("/{storeId}/status")
    public StoreResponse changeStatus(@AuthenticationPrincipal AuthUser authUser,
                                      @PathVariable Long storeId,
                                      @Valid @RequestBody StoreStatusRequest request) {
        return storeService.changeStatus(authUser.userId(), storeId, request);
    }

    @PutMapping("/{storeId}/delivery-areas")
    public DeliveryAreaResponse changeDeliveryAreas(@AuthenticationPrincipal AuthUser authUser,
                                                    @PathVariable Long storeId,
                                                    @Valid @RequestBody DeliveryAreaRequest request) {
        return storeService.changeDeliveryAreas(authUser.userId(), storeId, request);
    }

}
