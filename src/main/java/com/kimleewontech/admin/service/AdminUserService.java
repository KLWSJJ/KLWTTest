package com.kimleewontech.admin.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimleewontech.cart.service.CartService;
import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.order.service.OrderService;
import com.kimleewontech.user.service.UserService;

import lombok.RequiredArgsConstructor;

// 관리자 회원관리기능
// AdminService가 주문, 장바구니를 직접 부르면 상품이랑 순환참조가 생겨서 따로 분리합니다.
// 이 서비스는 컨트롤러에서만 호출합니다. (다시 순환이 생기는걸 막아요)
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminUserService {

	private final UserService userService;
	private final AdminService adminService;
	private final OrderService orderService;
	private final CartService cartService;

	// 관리자 회원 삭제: 관리자면 먼저 관리자 해제, 진행 중인 주문이 있으면 삭제할 수 없습니다.
	@Transactional
	public void removeUser(Long userId) {
		if (adminService.isAdmin(userId)) {
			throw new BusinessException(ErrorCode.CANNOT_DELETE_ADMIN_USER);
		}
		if (orderService.hasOrderInProgress(userId)) {
			throw new BusinessException(ErrorCode.ORDER_IN_PROGRESS);
		}
		// 장바구니를 먼저 비웁니다.
		cartService.clearCartByUser(userId);
		userService.removeUser(userId);
	}

}
