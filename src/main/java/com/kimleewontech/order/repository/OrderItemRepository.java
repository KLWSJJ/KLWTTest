package com.kimleewontech.order.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.kimleewontech.order.entity.OrderItem;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
}
