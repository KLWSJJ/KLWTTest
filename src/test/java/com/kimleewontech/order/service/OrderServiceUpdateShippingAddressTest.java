package com.kimleewontech.order.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.common.security.auth.AuthMember;
import com.kimleewontech.order.dto.request.OrderUpdateRequest;
import com.kimleewontech.order.dto.response.OrderUpdateResponse;
import com.kimleewontech.order.entity.Order;
import com.kimleewontech.order.enums.OrderStatus;
import com.kimleewontech.order.repository.OrderRepository;
import com.kimleewontech.user.entity.User;

import jakarta.validation.Validation;
import jakarta.validation.Validator;

@ExtendWith(MockitoExtension.class)
class OrderServiceUpdateShippingAddressTest {

	private static final Long ORDER_ID = 1L;
	private static final Long MEMBER_ID = 10L;

	@Mock
	private OrderRepository orderRepository;

	@InjectMocks
	private OrderService orderService;

	private final AuthMember member = mock(AuthMember.class);

	private Order order(OrderStatus status) {
		Order order = Order.create(mock(User.class), 30000L, "서울시 강남구");
		ReflectionTestUtils.setField(order, "status", status);
		return order;
	}

	private OrderUpdateRequest addressRequest(String address) {
		OrderUpdateRequest request = new OrderUpdateRequest();
		ReflectionTestUtils.setField(request, "shippingAddress", address);
		return request;
	}

	@ParameterizedTest
	@EnumSource(value = OrderStatus.class, names = {"PENDING_PAYMENT", "ORDERED", "PREPARING"})
	void 배송_준비_전_주문은_배송지를_변경할_수_있다(OrderStatus status) {
		Order order = order(status);
		given(member.getMemberId()).willReturn(MEMBER_ID);
		given(orderRepository.findByIdAndUserIdForUpdate(ORDER_ID, MEMBER_ID)).willReturn(Optional.of(order));

		OrderUpdateResponse response = orderService.updateShippingAddress(ORDER_ID, addressRequest("부산시 해운대구"), member);

		assertThat(response.getShippingAddress()).isEqualTo("부산시 해운대구");
		assertThat(order.getShippingAddress()).isEqualTo("부산시 해운대구");
	}

	@ParameterizedTest
	@EnumSource(value = OrderStatus.class, names = {"PENDING_PAYMENT", "ORDERED", "PREPARING"},
		mode = EnumSource.Mode.EXCLUDE)
	void 배송_준비_이후_주문은_배송지를_변경할_수_없다(OrderStatus status) {
		Order order = order(status);
		given(member.getMemberId()).willReturn(MEMBER_ID);
		given(orderRepository.findByIdAndUserIdForUpdate(ORDER_ID, MEMBER_ID)).willReturn(Optional.of(order));

		assertThatThrownBy(() -> orderService.updateShippingAddress(ORDER_ID, addressRequest("부산시 해운대구"), member))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.ORDER_ADDRESS_NOT_EDITABLE);
		assertThat(order.getShippingAddress()).isEqualTo("서울시 강남구");
	}

	@Test
	void 없거나_다른_회원의_주문_배송지를_변경하면_404() {
		given(member.getMemberId()).willReturn(MEMBER_ID);
		given(orderRepository.findByIdAndUserIdForUpdate(ORDER_ID, MEMBER_ID)).willReturn(Optional.empty());

		assertThatThrownBy(() -> orderService.updateShippingAddress(ORDER_ID, addressRequest("부산시 해운대구"), member))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.ORDER_NOT_FOUND);
	}

	@Test
	void 배송지가_비었거나_255자를_넘으면_요청_검증에_실패한다() {
		Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

		assertThat(validator.validate(addressRequest(" "))).isNotEmpty();
		assertThat(validator.validate(addressRequest(null))).isNotEmpty();
		assertThat(validator.validate(addressRequest("a".repeat(256)))).isNotEmpty();
		assertThat(validator.validate(addressRequest("a".repeat(255)))).isEmpty();
	}
}
