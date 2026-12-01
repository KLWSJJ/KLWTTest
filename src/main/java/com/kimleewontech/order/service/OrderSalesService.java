package com.kimleewontech.order.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimleewontech.order.dto.info.OrderDailySalesInfo;
import com.kimleewontech.order.dto.info.OrderSalesInfo;
import com.kimleewontech.order.repository.OrderSalesRepository;
import com.kimleewontech.order.repository.OrderSalesRepository.DailySalesTotal;
import com.kimleewontech.order.repository.OrderSalesRepository.SalesTotal;

import lombok.RequiredArgsConstructor;

// 매출 대시보드 집계 (관리자 도메인에서 사용)
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderSalesService {

	private final OrderSalesRepository orderSalesRepository;

	// from ~ to (둘 다 포함) 기간의 결제/환불 합계와 날짜별 합계
	public OrderSalesInfo findSalesSummary(LocalDate from, LocalDate to) {
		// 1. 날짜 → 시각 (to 당일까지 포함하려고 끝은 다음 날 0시 미만)
		LocalDateTime start = from.atStartOfDay();
		LocalDateTime end = to.plusDays(1).atStartOfDay();

		// 2. 기간 합계
		SalesTotal paid = orderSalesRepository.sumPaid(start, end);
		SalesTotal refunded = orderSalesRepository.sumRefunded(start, end);

		// 3. 날짜별 합계 (결제 날과 환불 날이 달라서 날짜로 합침)
		List<OrderDailySalesInfo> daily = mergeDaily(
			orderSalesRepository.sumPaidByDate(start, end),
			orderSalesRepository.sumRefundedByDate(start, end));

		return OrderSalesInfo.of(paid.getTotalAmount(), refunded.getTotalAmount(),
			paid.getOrderCount(), refunded.getOrderCount(), daily);
	}

	// 결제 날짜별 목록과 환불 날짜별 목록을 날짜 기준으로 합칩니다.
	// 같은 날짜는 한 줄로 합치고, 한쪽에만 있는 날은 없는 값을 0으로 채웁니다. (날짜 순 정렬)
	private List<OrderDailySalesInfo> mergeDaily(List<DailySalesTotal> paidByDate,
		List<DailySalesTotal> refundedByDate) {
		// TreeMap은 날짜(키) 순서로 정렬해서 보관
		Map<LocalDate, long[]> byDate = new TreeMap<>();

		// [0] 결제 금액, [1] 환불 금액, [2] 결제된 주문 수
		for (DailySalesTotal paid : paidByDate) {
			long[] values = byDate.computeIfAbsent(paid.getSalesDate(), date -> new long[3]);
			values[0] = paid.getTotalAmount();
			values[2] = paid.getOrderCount();
		}
		for (DailySalesTotal refunded : refundedByDate) {
			long[] values = byDate.computeIfAbsent(refunded.getSalesDate(), date -> new long[3]);
			values[1] = refunded.getTotalAmount();
		}

		List<OrderDailySalesInfo> daily = new ArrayList<>();
		for (Map.Entry<LocalDate, long[]> entry : byDate.entrySet()) {
			long[] values = entry.getValue();
			daily.add(OrderDailySalesInfo.of(entry.getKey(), values[0], values[1], values[2]));
		}
		return daily;
	}
}