package com.kimleewontech.order.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kimleewontech.order.entity.Order;
import com.kimleewontech.order.enums.OrderStatus;

// 관리자 주문 목록 조회 (주문번호 · 회원 이메일 검색, 상태 필터)
public interface OrderAdminQueryRepository extends JpaRepository<Order, Long> {

	/**
	 * 전체 주문을 검색한다. (keyword, status가 null이면 조건 제외)
	 *
	 * @param keyword  %, _ 가 이스케이프된 검색어 (주문번호 또는 회원 이메일)
	 * @param status   주문 상태
	 * @param pageable 페이지, 개수, 정렬
	 */
	@Query(value = """
		SELECT o FROM Order o
		JOIN FETCH o.user u
		WHERE (:status IS NULL OR o.status = :status)
		  AND (:keyword IS NULL
		       OR o.orderNumber LIKE CONCAT('%', :keyword, '%') ESCAPE '\\'
		       OR u.email LIKE CONCAT('%', :keyword, '%') ESCAPE '\\')
		""",
		countQuery = """
			SELECT COUNT(o) FROM Order o
			JOIN o.user u
			WHERE (:status IS NULL OR o.status = :status)
			  AND (:keyword IS NULL
			       OR o.orderNumber LIKE CONCAT('%', :keyword, '%') ESCAPE '\\'
			       OR u.email LIKE CONCAT('%', :keyword, '%') ESCAPE '\\')
			""")
	Page<Order> findAdminOrders(@Param("keyword") String keyword,
		@Param("status") OrderStatus status,
		Pageable pageable);
}