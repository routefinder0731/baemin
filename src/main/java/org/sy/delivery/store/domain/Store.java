package org.sy.delivery.store.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.sy.delivery.common.entity.BaseEntity;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "stores")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Store extends BaseEntity {

    private Long ownerId;
    private String name;

    @Enumerated(EnumType.STRING)
    private StoreCategory category;

    @Enumerated(EnumType.STRING)
    private StoreStatus status;

    @ElementCollection
    @CollectionTable(name = "store_delivery_areas",
                     joinColumns = @JoinColumn(name = "store_id"))
    @Column(name = "dong_code")
    private Set<String> deliveryDongCodes = new HashSet<>();

    private int minOrderAmount;
    private int deliveryFee;

    public Store(Long id, Long ownerId, String name, StoreCategory category, int minOrderAmount, int deliveryFee) {
        super(id);
        this.ownerId = ownerId;
        this.name = name;
        this.category = category;
        this.status = StoreStatus.CLOSED;
        this.minOrderAmount = minOrderAmount;
        this.deliveryFee = deliveryFee;
    }

    public void open() {
        this.status = StoreStatus.OPEN;
    }

    public void close() {
        this.status = StoreStatus.CLOSED;
    }

    public void update(String name, int minOrderAmount, int deliveryFee) {
        this.name = name;
        this.minOrderAmount = minOrderAmount;
        this.deliveryFee = deliveryFee;
    }

    public boolean isOwnedBy(Long userId) {
        return this.ownerId.equals(userId);
    }

    // 배달 가능 동네 목록 전부 교체
    // Hibernate가 추적하는 컬렉션 객체를 유지해야 하므로 새 Set을 대입하지 않고 비운 뒤 통으로 채운다.
    public void changeDeliveryAreas(Set<String> dongCodes) {
        this.deliveryDongCodes.clear();
        this.deliveryDongCodes.addAll(dongCodes);
    }
}
