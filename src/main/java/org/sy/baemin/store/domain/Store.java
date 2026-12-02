package org.sy.baemin.store.domain;

import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.sy.baemin.common.entity.BaseEntity;

import java.util.List;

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



}
