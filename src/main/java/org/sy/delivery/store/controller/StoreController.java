package org.sy.delivery.store.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.sy.delivery.store.domain.StoreCategory;
import org.sy.delivery.store.dto.StoreResponse;
import org.sy.delivery.store.service.StoreService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/stores")
@RequiredArgsConstructor
public class StoreController {

    private final StoreService storeService;

    // 우리 동네로 배달되는 영업 중인 가게 목록 (로그인한 누구나)
    @GetMapping
    public List<StoreResponse> getStoresInDong(@RequestParam String dongCode,
                                               @RequestParam(required = false) StoreCategory category) {
        return storeService.getStoresInDong(dongCode, category);
    }
}