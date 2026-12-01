package org.sy.baemin.store.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.sy.baemin.common.id.SnowflakeIdGenerator;
import org.sy.baemin.store.domain.Store;
import org.sy.baemin.store.domain.StoreRepository;
import org.sy.baemin.store.dto.StoreCreateRequest;
import org.sy.baemin.store.dto.StoreResponse;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StoreService {

    private final StoreRepository storeRepository;
    private final SnowflakeIdGenerator idGenerator;

    @Transactional
    public StoreResponse register(Long ownerId, StoreCreateRequest request) {

        Store store = new Store(
                idGenerator.nextId(),
                ownerId,
                request.name(),
                request.category(),
                request.minOrderAmount(),
                request.deliveryFee()
        );

        storeRepository.save(store);
        return StoreResponse.from(store);
    }

    public List<StoreResponse> getMyStores(Long ownerId) {
        return storeRepository.findAllByOwnerId(ownerId).stream()
                .map(StoreResponse::from)
                .toList();
    }
}
