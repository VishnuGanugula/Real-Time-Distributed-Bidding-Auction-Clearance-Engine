package com.klef.soa.sdp.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.klef.soa.sdp.dto.PaymentRequest;
import com.klef.soa.sdp.dto.PaymentResponse;
import com.klef.soa.sdp.entity.PaymentStatus;
import com.klef.soa.sdp.exception.ResourceNotFoundException;
import com.klef.soa.sdp.client.BiddingClient;
import com.klef.soa.sdp.client.UserClient;
import com.klef.soa.sdp.entity.Payment;
import com.klef.soa.sdp.repository.PaymentRepository;

@Service
public class PaymentServiceImpl implements PaymentService
{
	
	@Autowired
	private PaymentRepository repository;

	@Autowired
	private UserClient userClient;

	@Autowired
	private BiddingClient biddingClient;

    @Override
    @Transactional
    public PaymentResponse createPayment(PaymentRequest request) 
    {
        Payment payment = Payment.builder()
                .amount(request.getAmount())
                .currency(request.getCurrency())
                .paymentMethod(request.getPaymentMethod())
                .status(PaymentStatus.PENDING)
                .gatewayTransactionId("TXN-" + UUID.randomUUID().toString()) // Mock external ID
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        Payment savedPayment = repository.save(payment);

        return mapToResponse(savedPayment);
    }

    @Override
    public PaymentResponse getPaymentById(Long id) 
    {
        Payment payment = repository.findById(id)
                .orElseThrow(() -> 
                        new ResourceNotFoundException("Payment not found with id : " + id));

        return mapToResponse(payment);
    }

    @Override
    @Transactional
    public PaymentResponse updatePaymentStatus(String gatewayTransactionId, String externalStatus) 
    {
        Payment payment = repository.findByGatewayTransactionId(gatewayTransactionId)
                .orElseThrow(() -> 
                        new ResourceNotFoundException("Payment not found with gateway transaction id : " + gatewayTransactionId));

        if ("succeeded".equalsIgnoreCase(externalStatus)) {
            payment.setStatus(PaymentStatus.COMPLETED);
        } else if ("failed".equalsIgnoreCase(externalStatus)) {
            payment.setStatus(PaymentStatus.FAILED);
        }
        
        payment.setUpdatedAt(LocalDateTime.now());

        Payment updatedPayment = repository.save(payment);

        return mapToResponse(updatedPayment);
    }
    @Override
    @Transactional
    @CircuitBreaker(
            name = "ExternalPaymentGateway", 
            fallbackMethod = "refundPaymentFallback"
    )
    public PaymentResponse refundPayment(Long id) 
    {
        Payment payment = repository.findById(id)
                .orElseThrow(() -> 
                        new ResourceNotFoundException("Payment not found with id : " + id));

        if (payment.getStatus() != PaymentStatus.COMPLETED) {
            throw new IllegalStateException("Cannot refund a payment that is currently: " + payment.getStatus());
        }
        
        System.out.println("Attempting to connect to External Payment Gateway for refund...");
        // throw new RuntimeException("External Gateway is down!"); // Uncomment to test fallback

        payment.setStatus(PaymentStatus.REFUNDED);
        payment.setUpdatedAt(LocalDateTime.now());
        
        Payment refundedPayment = repository.save(payment);

        return mapToResponse(refundedPayment);
    }

    public PaymentResponse refundPaymentFallback(Long id, Throwable throwable) 
    {
        System.out.println("================================");
        System.out.println("External Payment Gateway is unavailable!");
        System.out.println("Circuit Breaker Fallback executed for Payment ID: " + id);
        System.out.println("Reason: " + throwable.getMessage());
        System.out.println("================================");

        // Return a safe default response indicating the refund is queued/delayed, 
        // rather than crashing the user's application.
        return PaymentResponse.builder()
                .paymentId(id)
                .status("REFUND_DELAYED_DUE_TO_GATEWAY_OUTAGE")
                .build();
    }

    @Override
    public List<PaymentResponse> getStuckPendingPayments() 
    {
        return repository.findByStatus(PaymentStatus.PENDING)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public PaymentResponse checkout(PaymentRequest request) 
    {
        Payment payment = Payment.builder()
                .amount(request.getAmount())
                .currency(request.getCurrency() != null ? request.getCurrency() : "USD")
                .paymentMethod(request.getPaymentMethod() != null ? request.getPaymentMethod() : "MOCK_GATEWAY")
                .status(PaymentStatus.COMPLETED)
                .gatewayTransactionId("CHG-" + UUID.randomUUID().toString())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        Payment savedPayment = repository.save(payment);
        return mapToResponse(savedPayment);
    }

    @Override
    @Transactional
    public PaymentResponse handleWebhook(java.util.Map<String, String> payload) 
    {
        String gatewayTxnId = payload.get("gatewayTransactionId");
        String statusStr = payload.get("status");
        if (gatewayTxnId == null) {
            throw new IllegalArgumentException("gatewayTransactionId is required in webhook payload");
        }
        return updatePaymentStatus(gatewayTxnId, statusStr != null ? statusStr : "succeeded");
    }

    @Override
    @Transactional
    public PaymentResponse processWinningBid(Long auctionId, Long userId, Double amount) 
    {
        System.out.println("Processing winning bid invoice generation for auctionId=" + auctionId + ", userId=" + userId);
        Payment payment = Payment.builder()
                .amount(BigDecimal.valueOf(amount != null ? amount : 0.0))
                .currency("USD")
                .paymentMethod("WINNING_BID_INVOICE")
                .status(PaymentStatus.COMPLETED)
                .gatewayTransactionId("INV-" + auctionId + "-" + UUID.randomUUID().toString().substring(0, 8))
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        Payment savedPayment = repository.save(payment);
        return mapToResponse(savedPayment);
    }

    private PaymentResponse mapToResponse(Payment payment) 
    {
        return PaymentResponse.builder()
                .paymentId(payment.getId())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .status(payment.getStatus().name())
                .gatewayTransactionId(payment.getGatewayTransactionId())
                .build();
    }
}