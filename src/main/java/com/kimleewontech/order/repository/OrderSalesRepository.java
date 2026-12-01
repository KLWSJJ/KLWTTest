package com.kimleewontech.order.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kimleewontech.order.entity.Order;

// 매출 대시보드 집계 (결제는 paid_at, 환불은 refunded_at 기준)
public interface OrderSalesRepository extends JpaRepository<Order, Long> {

	// 기간 결제 합계 (start 이상, end 미만)
	@Query("""
		SELECT COALESCE(SUM(o.totalAmount), 0) AS totalAmount, COUNT(o) AS orderCount
		FROM Order o
		WHERE o.paidAt >= :start AND o.paidAt < :end
		""")
	SalesTotal sumPaid(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

	// 기간 환불 합계 (start 이상, end 미만)
	@Query("""
		SELECT COALESCE(SUM(o.totalAmount), 0) AS totalAmount, COUNT(o) AS orderCount
		FROM Order o
		WHERE o.refundedAt >= :start AND o.refundedAt < :end
		""")
	SalesTotal sumRefunded(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

	// 날짜별 결제 합계 (결제가 있는 날만, 날짜 순)
	@Query("""
		SELECT CAST(o.paidAt AS LocalDate) AS salesDate,
		       SUM(o.totalAmount) AS totalAmount, COUNT(o) AS orderCount
		FROM Order o
		WHERE o.paidAt >= :start AND o.paidAt < :end
		GROUP BY CAST(o.paidAt AS LocalDate)
		ORDER BY CAST(o.paidAt AS LocalDate)
		""")
	List<DailySalesTotal> sumPaidByDate(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

	// 날짜별 환불 합계 (환불이 있는 날만, 날짜 순)
	@Query("""
		SELECT CAST(o.refundedAt AS LocalDate) AS salesDate,
		       SUM(o.totalAmount) AS totalAmount, COUNT(o) AS orderCount
		FROM Order o
		WHERE o.refundedAt >= :start AND o.refundedAt < :end
		GROUP BY CAST(o.refundedAt AS LocalDate)
		ORDER BY CAST(o.refundedAt AS LocalDate)
		""")
	List<DailySalesTotal> sumRefundedByDate(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

	// 기간 합계 쿼리의 결과
	interface SalesTotal {
		Long getTotalAmount();

		Long getOrderCount();
	}

	// 날짜별 합계 쿼리의 결과 중 하루치
	interface DailySalesTotal {
		LocalDate getSalesDate();

		Long getTotalAmount();

		Long getOrderCount();
	}
}