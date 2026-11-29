package com.kimleewontech.order.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.kimleewontech.order.entity.Order;

public interface OrderRepository extends JpaRepository<Order, Long> {
}
