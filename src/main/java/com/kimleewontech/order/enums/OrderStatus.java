package com.kimleewontech.order.enums;

public enum OrderStatus {
	PENDING_PAYMENT, // 결제대기
	ORDERED,         // 주문 완료
	PREPARING,       // 상품준비중
	READY_TO_SHIP,   // 배송준비중
	SHIPPING,        // 배송중
	DELIVERED,       // 배송완료
	REFUNDED,        // 환불완료
	CANCELLED        // 주문취소
}
