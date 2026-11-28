package com.klef.soa.sdp.service;

import java.math.BigDecimal;
import java.util.List;

import com.klef.soa.sdp.dto.PaymentRequest;
import com.klef.soa.sdp.dto.PaymentResponse;
import com.klef.soa.sdp.entity.PaymentStatus;

public interface PaymentService {

    PaymentResponse createPayment(PaymentRequest request, Long currentUserId, boolean isAdmin);

    PaymentResponse getPaymentById(Long paymentId, Long currentUserId, boolean isAdmin);

    PaymentResponse updatePaymentStatus(String gatewayTransactionId, PaymentStatus status, BigDecimal webhookAmount);

    PaymentResponse completePayment(String gatewayTransactionId);

    PaymentResponse refundPayment(Long paymentId);

    List<PaymentResponse> getStuckPendingPayments();
}
