package com.klef.soa.sdp.service;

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
import com.klef.soa.sdp.entity.Payment;
import com.klef.soa.sdp.repository.PaymentRepository;


@Service
public class PaymentServiceImpl implements PaymentService
{
	
	@Autowired
	private PaymentRepository repository;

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