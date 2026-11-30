package com.kimleewontech.order.dto.response;

import com.kimleewontech.order.entity.Order;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class OrderCreateResponse {

	private Long orderId;

	private String orderNumber;

	private Long totalAmount;

	private String status;

	public static OrderCreateResponse from(Order order) {
		return new OrderCreateResponse(
			order.getId(),
			order.getOrderNumber(),
			order.getTotalAmount(),
			order.getStatus().name()
		);
	}
}
