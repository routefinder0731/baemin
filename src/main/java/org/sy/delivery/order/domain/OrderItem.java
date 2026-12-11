package org.sy.delivery.order.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.sy.delivery.common.entity.BaseEntity;

@Entity
@Table(name = "order_items")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderItem extends BaseEntity {
    private Long orderId;
    private Long menuId;
    private String menuName;
    private int unitPrice;
    private int quantity;

    public OrderItem(Long id, Long orderId, Long menuId, String menuName, int unitPrice, int quantity) {
        super(id);
        this.orderId = orderId;
        this.menuId = menuId;
        this.menuName = menuName;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
    }

    // 이 항목의 금액 (단가 × 수량)
    public int getLineTotal() {
        return unitPrice * quantity;
    }
}
