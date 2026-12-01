package com.kimleewontech.order.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimleewontech.common.util.EscapeUtil;
import com.kimleewontech.order.dto.info.OrderAdminInfo;
import com.kimleewontech.order.enums.OrderStatus;
import com.kimleewontech.order.repository.OrderAdminQueryRepository;

import lombok.RequiredArgsConstructor;

// 관리자 주문 목록 조회 (관리자 도메인에서 사용)
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderAdminQueryService {

	private final OrderAdminQueryRepository orderAdminQueryRepository;

	// 주문번호 또는 회원 이메일 검색, 상태 필터 (keyword, status가 null이면 전체)
	public Page<OrderAdminInfo> findAdminOrders(String keyword, OrderStatus status, Pageable pageable) {
		return orderAdminQueryRepository.findAdminOrders(EscapeUtil.escapeKeyword(keyword), status, pageable)
			.map(OrderAdminInfo::from);
	}
}