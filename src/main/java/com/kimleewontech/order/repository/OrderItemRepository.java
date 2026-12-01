package com.kimleewontech.order.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.kimleewontech.order.entity.OrderItem;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

	// 주문의 주문 항목 목록, 상품 ID 순 (재고 복구 시 락 순서를 통일해 데드락 방지)
	List<OrderItem> findAllByOrder_IdOrderByProduct_IdAsc(Long orderId);
}
