package org.sy.delivery.cart.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.sy.delivery.cart.domain.CartItem;
import org.sy.delivery.cart.domain.CartItemRepository;
import org.sy.delivery.cart.dto.CartItemAddRequest;
import org.sy.delivery.cart.dto.CartItemInfo;
import org.sy.delivery.cart.dto.CartItemResponse;
import org.sy.delivery.cart.dto.CartQuantityRequest;
import org.sy.delivery.cart.dto.CartResponse;
import org.sy.delivery.common.BusinessException;
import org.sy.delivery.common.ErrorCode;
import org.sy.delivery.common.id.SnowflakeIdGenerator;
import org.sy.delivery.menu.dto.MenuInfo;
import org.sy.delivery.menu.service.MenuService;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CartService {

    private final CartItemRepository cartItemRepository;
    private final MenuService menuService;
    private final SnowflakeIdGenerator idGenerator;

    public CartResponse getCart(Long userId) {
        List<CartItem> items = cartItemRepository.findAllByUserId(userId);
        if (items.isEmpty()) {
            return new CartResponse(null, List.of(), 0);
        }

        List<Long> menuIds = items.stream()
                .map(CartItem::getMenuId)
                .toList();

        Map<Long, MenuInfo> menus = menuService.getMenuInfos(menuIds).stream()
                .collect(Collectors.toMap(MenuInfo::id, Function.identity()));

        List<CartItemResponse> cartItemResponses = items.stream()
                .map(item -> {
                    MenuInfo menuInfo = menus.get(item.getMenuId());
                    return new CartItemResponse(
                            item.getMenuId().toString(),
                            menuInfo.name(),
                            menuInfo.price(),
                            item.getQuantity(),
                            menuInfo.price() * item.getQuantity(),
                            menuInfo.status()
                    );
                })
                .toList();

        int totalPrice = cartItemResponses.stream()
                .mapToInt(CartItemResponse::lineTotal)
                .sum();

        return new CartResponse(
                items.get(0).getStoreId().toString(), cartItemResponses, totalPrice);
    }


    @Transactional
    public CartResponse addItem(Long userId, CartItemAddRequest request) {
        MenuInfo menu = menuService.getMenuInfo(request.menuId());

        if (menu.isSoldOut()) {
            throw new BusinessException(ErrorCode.MENU_SOLD_OUT);
        }

        List<CartItem> items = cartItemRepository.findAllByUserId(userId);
        boolean otherStore = items.stream()
                .anyMatch(item -> !item.getStoreId().equals(menu.storeId()));
        if (otherStore) {
            throw new BusinessException(ErrorCode.CART_STORE_MISMATCH);
        }

        cartItemRepository.findByUserIdAndMenuId(userId, menu.id())
                .ifPresentOrElse(
                        item -> item.addQuantity(request.quantity()),
                        () -> cartItemRepository.save(new CartItem(
                                idGenerator.nextId(),
                                userId,
                                menu.storeId(),
                                menu.id(),
                                request.quantity()
                        ))
                );
        return getCart(userId);
    }

    // 한가지 메뉴 수량 변경
    @Transactional
    public CartResponse changeQuantity(Long userId, Long menuId, CartQuantityRequest request) {
        CartItem cartItem = getCartItem(userId, menuId);
        cartItem.changeQuantity(request.quantity());
        return getCart(userId);
    }

    // 장바구니에서 메뉴 한줄 삭제
    @Transactional
    public void removeItem(Long userId, Long menuId) {
        CartItem cartItem = getCartItem(userId, menuId);
        cartItemRepository.delete(cartItem);
    }

    // 장바구니에서 메뉴 모두 삭제
    @Transactional
    public void clear(Long userId) {
        cartItemRepository.deleteAllByUserId(userId);
    }

    // 장바구니 항목을 조회한다 (주문 생성에서 사용)
    public List<CartItemInfo> getCartItems(Long userId) {
        return cartItemRepository.findAllByUserId(userId).stream()
                .map(CartItemInfo::from)
                .toList();
    }

    // 내 장바구니에서 메뉴 한 줄을 찾는다 (userId 조건으로 내것만 찾아짐)
    private CartItem getCartItem(Long userId, Long menuId) {
        return cartItemRepository.findByUserIdAndMenuId(userId, menuId)
                .orElseThrow(() -> new BusinessException(ErrorCode.CART_ITEM_NOT_FOUND));
    }

}
