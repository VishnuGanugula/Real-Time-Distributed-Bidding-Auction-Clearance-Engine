package com.klef.soa.sdp.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.klef.soa.sdp.dto.PaymentRequest;
import com.klef.soa.sdp.dto.PaymentResponse;
import com.klef.soa.sdp.dto.BidDTO;
import com.klef.soa.sdp.dto.UserDTO;
import com.klef.soa.sdp.client.BiddingClient;
import com.klef.soa.sdp.client.UserClient;
import com.klef.soa.sdp.entity.PaymentStatus;
import com.klef.soa.sdp.exception.ResourceNotFoundException;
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
        // 1. Check if the User is present and active (Service-to-Service call)
        UserDTO user = userClient.getUserById(request.getUserId());
        if (user == null || !user.getStatus()) {
            throw new IllegalStateException("Cannot process payment. User is invalid or inactive.");
        }

        // 2. Check if the Bid is valid and belongs to this user (Service-to-Service call)
        BidDTO winningBid = biddingClient.getHighestBid(request.getAuctionId());
        if (winningBid == null || !winningBid.getBidderId().equals(request.getUserId())) {
            throw new IllegalStateException("Cannot process payment. User is not the winning bidder.");
        }
        
        // 3. Prevent Underpayment Fraud
        if (request.getAmount().compareTo(BigDecimal.valueOf(winningBid.getAmount())) < 0) {
            throw new IllegalArgumentException("Payment amount is less than the winning bid amount.");
        }

        // 4. Create Payment Record (now including userId and auctionId)
        Payment payment = Payment.builder()
                .userId(request.getUserId())       // Added this
                .auctionId(request.getAuctionId()) // Added this
                .amount(request.getAmount())
                .currency(request.getCurrency())
                .paymentMethod(request.getPaymentMethod())
                .status(PaymentStatus.PENDING)
                .gatewayTransactionId("TXN-" + UUID.randomUUID().toString()) 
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
        System.out.println("Circuit Breaker Fallback executed for Payment ID: " + id);
        System.out.println("Reason: " + throwable.getMessage());
        System.out.println("================================");

        // Fetch the payment from the database so we don't lose the data
        Payment payment = repository.findById(id).orElse(null);

        if (payment != null) {
            // If we found it, map all the details, but override the status
            PaymentResponse response = mapToResponse(payment);
            response.setStatus("REFUND_DELAYED_DUE_TO_GATEWAY_OUTAGE");
            return response;
        }

        // Failsafe if the payment doesn't even exist in the database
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
                .userId(payment.getUserId())       // Added this
                .auctionId(payment.getAuctionId()) // Added this
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .status(payment.getStatus().name())
                .gatewayTransactionId(payment.getGatewayTransactionId())
                .build();
    }
}