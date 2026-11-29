package com.kimleewontech.order.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kimleewontech.order.entity.Order;

public interface OrderRepository extends JpaRepository<Order, Long> {

	// 결제대기 상태로 기준 시각보다 먼저 만들어진 주문 ID 목록 (스케줄러 만료 대상)
	@Query("SELECT o.id FROM Order o "
		+ "WHERE o.status = com.kimleewontech.order.enums.OrderStatus.PENDING_PAYMENT "
		+ "AND o.createdAt < :expiredBefore")
	List<Long> findExpiredPendingOrderIds(@Param("expiredBefore") LocalDateTime expiredBefore);

	/**
	 * 결제대기일 때만 주문취소로 변경한다.
	 *
	 * <ul>
	 *   <li>결제 확인과 동시에 들어와도 먼저 바꾼 쪽만 성공한다.</li>
	 *   <li>벌크 UPDATE는 JPA Auditing을 거치지 않으므로 updatedAt을 직접 갱신한다.</li>
	 * </ul>
	 *
	 * @param orderId 취소할 주문 ID
	 * @param now     취소 시각 (cancelledAt, updatedAt에 기록)
	 * @return 1이면 취소 성공, 0이면 이미 결제됐거나 취소된 주문
	 */
	@Modifying
	@Query("UPDATE Order o SET o.status = com.kimleewontech.order.enums.OrderStatus.CANCELLED, "
		+ "o.cancelledAt = :now, o.updatedAt = :now "
		+ "WHERE o.id = :orderId "
		+ "AND o.status = com.kimleewontech.order.enums.OrderStatus.PENDING_PAYMENT")
	int cancelIfPending(@Param("orderId") Long orderId, @Param("now") LocalDateTime now);
}
