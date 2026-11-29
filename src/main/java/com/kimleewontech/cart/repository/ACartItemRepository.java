package com.kimleewontech.cart.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kimleewontech.cart.entity.CartItem;

public interface ACartItemRepository extends JpaRepository<CartItem, Long> {

	// 요청한 항목 중 이 회원 장바구니에 있는 것만 조회 (남의 항목은 결과에서 빠짐)
	@Query("select ci from CartItem ci where ci.id in :cartItemIds and ci.cart.user.id = :userId")
	List<CartItem> findAllByIdInAndUserId(@Param("cartItemIds") List<Long> cartItemIds, @Param("userId") Long userId);

	// 벌크 삭제 후 실제로 지워진 행 수 반환
	@Modifying(clearAutomatically = true)
	@Query("delete from CartItem ci where ci.id in :cartItemIds")
	int deleteAllByIdIn(@Param("cartItemIds") List<Long> cartItemIds);
}