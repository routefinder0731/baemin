package org.sy.delivery.order.domain;

public enum OrderStatus {
    PENDING_PAYMENT,    // 결제 대기
    ORDERED,            // 결제 완료, 사장님 수락 대기
    COOKING,            // 조리 중
    RIDER_ASSIGNED,     // 배차 완료
    DELIVERING,         // 배달 중
    DELIVERED,          // 배달 완료
    CANCELED            // 취소
}
