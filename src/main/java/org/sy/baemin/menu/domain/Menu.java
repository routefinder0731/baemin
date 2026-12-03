package org.sy.baemin.menu.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.sy.baemin.common.entity.BaseEntity;

@Entity
@Table(name = "menus")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Menu extends BaseEntity {

    private Long storeId;

    private String name;

    private int price;

    private int stock;

    @Enumerated(EnumType.STRING)
    private MenuStatus status;

    // 새 메뉴 등록 시 판매중(ON_SALE)로 시작
    public Menu(Long id, Long storeId, String name, int price, int stock) {
        super(id);
        this.storeId = storeId;
        this.name = name;
        this.price = price;
        this.stock = stock;
        this.status = MenuStatus.ON_SALE;
    }

    public void update(String name, int price, int stock) {
        this.name = name;
        this.price = price;
        this.stock = stock;
    }

    public void markSoldOut() {
        this.status = MenuStatus.SOLD_OUT;
    }

    public void markOnSale() {
        this.status = MenuStatus.ON_SALE;
    }

    public boolean belongsTo(Long storeId) {
        return this.storeId.equals(storeId);
    }

}
