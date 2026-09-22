package com.klef.soa.sdp.service;

import java.util.List;

import com.klef.soa.sdp.dto.PaymentRequest;
import com.klef.soa.sdp.dto.PaymentResponse;

public interface PaymentService {
    
    // Create a new transaction record (Called by Auction Service)
    PaymentResponse createPayment(PaymentRequest request);
    
    // Fetch the status of an existing payment
    PaymentResponse getPaymentById(Long paymentId);
    
    // Update the payment status based on Webhook from Stripe/Razorpay
    PaymentResponse updatePaymentStatus(String gatewayTransactionId, String externalStatus);
    
    // Initiate a refund for a completed payment
    PaymentResponse refundPayment(Long paymentId);
    
    // Find stuck payments (For internal cron jobs)
    List<PaymentResponse> getStuckPendingPayments();

    PaymentResponse checkout(PaymentRequest request);

    PaymentResponse handleWebhook(java.util.Map<String, String> payload);

    PaymentResponse processWinningBid(Long auctionId, Long userId, Double amount);
}