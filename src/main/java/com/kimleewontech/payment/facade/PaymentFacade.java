package com.kimleewontech.payment.facade;

import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.order.entity.Order;
import com.kimleewontech.order.service.OrderService;
import com.kimleewontech.payment.dto.info.PaymentGatewayInfo;
import com.kimleewontech.payment.dto.info.WebhookProcessInfo;
import com.kimleewontech.payment.dto.response.PaymentConfirmResponse;
import com.kimleewontech.payment.entity.Payment;
import com.kimleewontech.payment.gateway.PaymentGateway;
import com.kimleewontech.payment.service.PaymentService;
import com.kimleewontech.payment.service.WebhookService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class PaymentFacade {
	// 속성
	private final PaymentService paymentService;
	private final OrderService orderService;
	private final PaymentGateway paymentGateway;
	private final TransactionTemplate transactionTemplate;
	private final WebhookService webhookService;

	// 기능
	// 1. 결제 완료 확인
	public PaymentConfirmResponse confirmPayment(Long userId, Long orderId, String portonePaymentId) {
		// 1-1. 주문 생성 때 만들어진 PortonePaymentId 값이 DB에 존재하는 지 검증
		Payment payment = paymentService.findPayment(portonePaymentId);

		// 1-2. 주문서 고유 식별자 값이 DB에 존재하는 지 검증
		Order order = orderService.findMyOrder(orderId, userId);

		// 1-3. 주문 생성 때 만들어진 고유 식별자값과 PortOnePaymentId가 같은 테이블에 있는 지 비교 검증
		if (!payment.getOrder().getId().equals(order.getId())) {
			throw new BusinessException(ErrorCode.PAYMENT_NOT_FOUND);
		}
		// 1-4. PortOne에 검증할 데이터를 조회 요청한다.
		PaymentGatewayInfo info = paymentGateway.getPayment(portonePaymentId);

		// 1-5. PortOne에서 받아온 상태 값이 PAID(결제 확인 성공) 인지 검증
		if (!info.isPaid()) {
			throw new BusinessException(ErrorCode.PAYMENT_NOT_PAID);
		}
		// 1-6. PortOne에서 받아온 금액 값이 DB에 있는 금액값과 동일한지 검증
		if (!info.isAmountMatched(payment.getAmount())) {
			throw new BusinessException(ErrorCode.AMOUNT_MISMATCH);
		}
		// 1-7. 주문완료 + 결제완료 한 트랜잭션으로 처리
		completeOrderAndPayment(orderId, portonePaymentId, info);

		// 1-8. 결제 완료 응답 반환
		return PaymentConfirmResponse.of(order.getId(), order.getOrderNumber(), payment.getAmount(),
			info.getMethod(), info.getPaidAt());
	}

	// 2. 주문완료 + 결제완료 (결제 확인 · 웹훅 공통 사용 기능)
	private void completeOrderAndPayment(Long orderId, String portonePaymentId, PaymentGatewayInfo info) {
		// 2-1. 트랜잭션 시작 (반환값 없음 = executeWithoutResult)
		transactionTemplate.executeWithoutResult(status -> {
			// 2-2. 주문이 결제대기일 때만 주문완료 + PortOne 결제 시간 저장 → 바뀐 행 수 반환
			int updatedRows = orderService.completeOrderIfPending(orderId, info.getPaidAt());

			// 2-3. 0건이면 웹훅이 먼저 처리한 것 → 결제는 건드리지 않고 종료
			if (updatedRows == 0) {
				return;
			}

			// 2-4. 결제 READY → PAID + 결제수단, 결제 시각 저장
			paymentService.completePayment(portonePaymentId, info.getMethod(), info.getPaidAt());
		});
	}

	// 3. 포트원 웹훅 처리
	public void processWebhook(String webhookId, String webhookTimestamp,
		String webhookSignature, String body) {

		// 웹훅 검증 및 처리에 필요한 정보 조회
		WebhookProcessInfo webhookProcessInfo = webhookService.processWebhook(
			webhookId, webhookTimestamp, webhookSignature, body);

		// 처리 대상이 아닌 경우 종료
		if (webhookProcessInfo == null) {
			return;
		}

		// 웹훅 처리에 필요한 정보 추출
		String eventType = webhookProcessInfo.getEventType();
		String portonePaymentId = webhookProcessInfo.getPortonePaymentId();
		Payment payment = webhookProcessInfo.getPayment();
		PaymentGatewayInfo info = webhookProcessInfo.getPaymentGatewayInfo();

		// 결제 완료 이벤트 처리
		if ("Transaction.Paid".equals(eventType)) {

			// 포트원 결제 상태 검증
			if (!info.isPaid()) {
				throw new BusinessException(ErrorCode.PAYMENT_NOT_PAID);
			}

			// 포트원 결제 금액 검증
			if (!info.isAmountMatched(payment.getAmount())) {
				throw new BusinessException(ErrorCode.AMOUNT_MISMATCH);
			}

			// 주문 및 결제 완료 공통 기능 호출
			completeOrderAndPayment(
				payment.getOrder().getId(), portonePaymentId, info);

			// 변경된 결제 정보 재조회
			Payment completedPayment = paymentService.findPayment(portonePaymentId);

			// DB의 결제 완료 상태 확인
			if (!completedPayment.isPaid()) {
				throw new BusinessException(ErrorCode.PAYMENT_NOT_PAID);
			}

			// 처리 완료된 웹훅 이벤트 저장
			webhookService.saveProcessedEvent(
				webhookId, eventType, portonePaymentId, body);

		} else if ("Transaction.Cancelled".equals(eventType)) {

			// 포트원 결제 취소 상태 확인
			if (!info.isCancelled()) {
				return;
			}

			// 결제 취소 웹훅 이벤트 저장
			webhookService.saveProcessedEvent(
				webhookId, eventType, portonePaymentId, body);
		}
	}
}