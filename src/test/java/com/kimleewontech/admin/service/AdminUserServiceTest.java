package com.kimleewontech.admin.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.kimleewontech.cart.service.CartService;
import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.order.service.OrderService;
import com.kimleewontech.user.service.UserService;

@ExtendWith(MockitoExtension.class)
class AdminUserServiceTest {

	private static final Long USER_ID = 5L;

	@Mock
	private UserService userService;

	@Mock
	private AdminService adminService;

	@Mock
	private OrderService orderService;

	@Mock
	private CartService cartService;

	@InjectMocks
	private AdminUserService adminUserService;

	// ===== 회원 삭제 =====

	@Test
	void 회원삭제_성공시_장바구니를_비우고_회원을_삭제() {
		// given
		given(adminService.isAdmin(USER_ID)).willReturn(false);
		given(orderService.hasOrderInProgress(USER_ID)).willReturn(false);

		// when
		adminUserService.removeUser(USER_ID);

		// then (장바구니 비우기 → 회원 삭제 순서)
		InOrder inOrder = inOrder(cartService, userService);
		inOrder.verify(cartService).clearCartByUser(USER_ID);
		inOrder.verify(userService).removeUser(USER_ID);
	}

	@Test
	void 회원삭제_관리자면_CANNOT_DELETE_ADMIN_USER_예외_삭제_안함() {
		// given
		given(adminService.isAdmin(USER_ID)).willReturn(true);

		// when & then
		assertThatThrownBy(() -> adminUserService.removeUser(USER_ID))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.CANNOT_DELETE_ADMIN_USER);

		then(orderService).should(never()).hasOrderInProgress(any());
		then(cartService).should(never()).clearCartByUser(any());
		then(userService).should(never()).removeUser(any());
	}

	@Test
	void 회원삭제_진행중_주문이_있으면_ORDER_IN_PROGRESS_예외_삭제_안함() {
		// given
		given(adminService.isAdmin(USER_ID)).willReturn(false);
		given(orderService.hasOrderInProgress(USER_ID)).willReturn(true);

		// when & then
		assertThatThrownBy(() -> adminUserService.removeUser(USER_ID))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.ORDER_IN_PROGRESS);

		then(cartService).should(never()).clearCartByUser(any());
		then(userService).should(never()).removeUser(any());
	}

	@Test
	void 회원삭제_없거나_탈퇴한_회원이면_USER_NOT_FOUND_예외() {
		// given
		given(adminService.isAdmin(USER_ID)).willReturn(false);
		given(orderService.hasOrderInProgress(USER_ID)).willReturn(false);
		willThrow(new BusinessException(ErrorCode.USER_NOT_FOUND))
			.given(userService).removeUser(USER_ID);

		// when & then
		assertThatThrownBy(() -> adminUserService.removeUser(USER_ID))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.USER_NOT_FOUND);
	}
}