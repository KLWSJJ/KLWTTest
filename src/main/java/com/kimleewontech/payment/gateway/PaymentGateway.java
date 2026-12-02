package com.kimleewontech.payment.gateway;

import com.kimleewontech.payment.dto.info.PaymentGatewayInfo;

public interface PaymentGateway {

	// PortOne 결제 단건조회 (GET /payments/{paymentId})
	PaymentGatewayInfo getPayment(String portonePaymentId);

	// PortOne 결제 취소 (POSE /payments/{paymentId}/cancel), 실패하면 PAYMENT_CANCLE_FAILED
	void canclePayment(String portonePaymentId, String reason);
}
