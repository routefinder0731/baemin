package org.sy.delivery.cart.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.sy.delivery.common.BusinessException;
import org.sy.delivery.common.ErrorCode;
import org.sy.delivery.common.entity.BaseEntity;

@Entity
@Table(name = "cart_items")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CartItem extends BaseEntity {

    private static final int MIN_QUANTITY = 1;
    private static final int MAX_QUANTITY = 99;

    private Long userId;
    private Long storeId;
    private Long menuId;
    private int quantity;

    public CartItem(Long id, Long userId, Long storeId, Long menuId, int quantity) {
        super(id);
        this.userId = userId;
        this.storeId = storeId;
        this.menuId = menuId;
        this.quantity = validateQuantity(quantity);
    }

    // 같은 메뉴를 또 담으면 수량을 더한다
    public void addQuantity(int quantity) {
        this.quantity = validateQuantity(this.quantity + quantity);
    }

    // 수량을 새 값으로 바꾼다
    public void changeQuantity(int quantity) {
        this.quantity = validateQuantity(quantity);
    }

    // 이 고객의 장바구니 항목인가
    public boolean isOwnedBy(Long userId) {
        return this.userId.equals(userId);
    }

    // 수량은 1 ~ 99개만 허용
    private static int validateQuantity(int quantity) {
        if (quantity < MIN_QUANTITY || quantity > MAX_QUANTITY) {
            throw new BusinessException(ErrorCode.CART_QUANTITY_EXCEEDED);
        }
        return quantity;
    }
}
