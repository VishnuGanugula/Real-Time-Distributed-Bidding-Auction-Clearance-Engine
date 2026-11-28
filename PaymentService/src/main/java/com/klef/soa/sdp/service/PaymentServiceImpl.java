package com.klef.soa.sdp.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import feign.FeignException;
import lombok.extern.slf4j.Slf4j;

import com.klef.soa.sdp.client.AuctionClient;
import com.klef.soa.sdp.client.BiddingClient;
import com.klef.soa.sdp.client.UserClient;
import com.klef.soa.sdp.dto.AuctionDTO;
import com.klef.soa.sdp.dto.BidDTO;
import com.klef.soa.sdp.dto.PaymentRequest;
import com.klef.soa.sdp.dto.PaymentResponse;
import com.klef.soa.sdp.dto.UserDTO;
import com.klef.soa.sdp.entity.Payment;
import com.klef.soa.sdp.entity.PaymentStatus;
import com.klef.soa.sdp.exception.ResourceNotFoundException;
import com.klef.soa.sdp.repository.PaymentRepository;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentServiceImpl implements PaymentService {

    private static final String DEFAULT_CURRENCY = "INR";
    private static final String DEFAULT_PAYMENT_METHOD = "ONLINE";

    private final PaymentRepository repository;
    private final UserClient userClient;
    private final BiddingClient biddingClient;
    private final AuctionClient auctionClient;

    @Value("${internal.service.secret:}")
    private String internalServiceSecret;

    @Override
    @Transactional
    public PaymentResponse createPayment(PaymentRequest request, Long currentUserId, boolean isAdmin) {
        Long auctionId = request.getAuctionId();

        // 1. Prevent duplicate active payments for the same auction.
        if (repository.existsByAuctionIdAndStatusIn(
                auctionId, List.of(PaymentStatus.PENDING, PaymentStatus.COMPLETED))) {
            throw new IllegalStateException("Payment already initiated or completed for auction: " + auctionId);
        }

        // 2. Verify auction exists and is CLOSED (never ACTIVE, SCHEDULED, CANCELLED, or PAID).
        AuctionDTO auction = auctionClient.getAuctionById(auctionId);
        if (auction == null || !"CLOSED".equalsIgnoreCase(auction.getStatus())) {
            throw new IllegalStateException("Auction is not closed for payment");
        }

        // 3. Read winner & winning amount from Auction snapshot, falling back to BiddingService.
        Long winnerId = auction.getWinnerId();
        BigDecimal winningAmount = auction.getWinningAmount();
        if (winnerId == null || winningAmount == null) {
            BidDTO winningBid = biddingClient.getHighestBid(auctionId);
            if (winningBid == null || winningBid.getBidderId() == null || winningBid.getAmount() == null) {
                throw new IllegalStateException("No winning bid found for auction: " + auctionId);
            }
            winnerId = winningBid.getBidderId();
            winningAmount = winningBid.getAmount();
        }

        // 4. Verify the caller is the winning bidder (or an ADMIN).
        if (!isAdmin && (currentUserId == null || !winnerId.equals(currentUserId))) {
            throw new AccessDeniedException("Only the winning bidder can pay for this auction");
        }

        // 5. Verify the winning bidder is active in UserService.
        UserDTO user = userClient.getUserById(winnerId);
        if (user == null || !Boolean.TRUE.equals(user.getStatus())) {
            throw new IllegalStateException("Cannot process payment. User is invalid or inactive.");
        }

        // 6. Lock userId and amount strictly from server-side services.
        LocalDateTime now = LocalDateTime.now();
        String currency = (request.getCurrency() == null || request.getCurrency().isBlank())
                ? DEFAULT_CURRENCY
                : request.getCurrency().trim().toUpperCase();
        String paymentMethod = (request.getPaymentMethod() == null || request.getPaymentMethod().isBlank())
                ? DEFAULT_PAYMENT_METHOD
                : request.getPaymentMethod().trim();

        Payment payment = Payment.builder()
                .userId(winnerId)
                .auctionId(auctionId)
                .amount(winningAmount)
                .currency(currency)
                .paymentMethod(paymentMethod)
                .status(PaymentStatus.PENDING)
                .gatewayTransactionId("TXN-" + UUID.randomUUID())
                .createdAt(now)
                .updatedAt(now)
                .build();

        try {
            return mapToResponse(repository.save(payment));
        } catch (DataIntegrityViolationException ex) {
            throw new IllegalStateException("Payment already initiated or completed for auction: " + auctionId, ex);
        }
    }

    @Override
    public PaymentResponse getPaymentById(Long paymentId, Long currentUserId, boolean isAdmin) {
        Payment payment = repository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found with id : " + paymentId));

        if (!isAdmin && (currentUserId == null || !payment.getUserId().equals(currentUserId))) {
            throw new AccessDeniedException("You are not allowed to view this payment");
        }

        return mapToResponse(payment);
    }

    @Override
    @Transactional
    public PaymentResponse updatePaymentStatus(
            String gatewayTransactionId,
            PaymentStatus status,
            BigDecimal webhookAmount) {
        if (status != PaymentStatus.COMPLETED && status != PaymentStatus.FAILED) {
            throw new IllegalArgumentException("Webhook status update only supports COMPLETED or FAILED");
        }

        Payment payment = repository.findByGatewayTransactionId(gatewayTransactionId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Payment not found with gateway transaction id : " + gatewayTransactionId));

        if (payment.getStatus() == PaymentStatus.REFUNDED) {
            throw new IllegalStateException("Cannot update status of a refunded payment");
        }

        if (status == PaymentStatus.COMPLETED) {
            if (webhookAmount == null || payment.getAmount().compareTo(webhookAmount) != 0) {
                throw new IllegalArgumentException("Webhook amount does not match expected payment amount");
            }
            if (payment.getStatus() != PaymentStatus.COMPLETED) {
                payment.setStatus(PaymentStatus.COMPLETED);
                payment.setUpdatedAt(LocalDateTime.now());
                payment = repository.save(payment);
            }
            // Payment completion is authoritative. A failure to update the auction's
            // display state must not turn a successful payment into an HTTP 500 or
            // roll back the completed payment record.
            try {
                auctionClient.markAuctionPaid(payment.getAuctionId(), internalServiceSecret);
            } catch (FeignException ex) {
                // The auction can be reconciled separately; return the completed payment.
                log.warn("Payment {} completed, but auction {} could not be marked PAID: {}",
                        payment.getGatewayTransactionId(), payment.getAuctionId(), ex.getMessage());
            }
            return mapToResponse(payment);
        }

        if (webhookAmount != null && payment.getAmount().compareTo(webhookAmount) != 0) {
            throw new IllegalArgumentException("Webhook amount does not match expected payment amount");
        }
        payment.setStatus(PaymentStatus.FAILED);
        payment.setUpdatedAt(LocalDateTime.now());
        return mapToResponse(repository.save(payment));
    }

    @Override
    @Transactional
    public PaymentResponse completePayment(String gatewayTransactionId) {
        Payment payment = repository.findByGatewayTransactionId(gatewayTransactionId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Payment not found with gateway transaction id : " + gatewayTransactionId));
        return updatePaymentStatus(gatewayTransactionId, PaymentStatus.COMPLETED, payment.getAmount());
    }

    @Override
    @Transactional
    @CircuitBreaker(name = "ExternalPaymentGateway", fallbackMethod = "refundPaymentFallback")
    public PaymentResponse refundPayment(Long id) {
        Payment payment = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found with id : " + id));

        if (payment.getStatus() != PaymentStatus.COMPLETED) {
            throw new IllegalStateException("Cannot refund a payment that is currently: " + payment.getStatus());
        }

        payment.setStatus(PaymentStatus.REFUNDED);
        payment.setUpdatedAt(LocalDateTime.now());
        return mapToResponse(repository.save(payment));
    }

    public PaymentResponse refundPaymentFallback(Long id, Throwable throwable) {
        Payment payment = repository.findById(id).orElse(null);
        if (payment != null) {
            PaymentResponse response = mapToResponse(payment);
            response.setStatus("REFUND_DELAYED_DUE_TO_GATEWAY_OUTAGE");
            return response;
        }
        return PaymentResponse.builder()
                .paymentId(id)
                .status("REFUND_DELAYED_DUE_TO_GATEWAY_OUTAGE")
                .build();
    }

    @Override
    public List<PaymentResponse> getStuckPendingPayments() {
        return repository.findByStatus(PaymentStatus.PENDING)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private PaymentResponse mapToResponse(Payment payment) {
        PaymentResponse response = PaymentResponse.builder()
                .paymentId(payment.getId())
                .userId(payment.getUserId())
                .auctionId(payment.getAuctionId())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .status(payment.getStatus().name())
                .gatewayTransactionId(payment.getGatewayTransactionId())
                .build();
        response.setMessage(switch (payment.getStatus()) {
            case COMPLETED -> "Transaction completed";
            case FAILED -> "Transaction failed";
            case PENDING -> "Transaction is pending";
            case REFUNDED -> "Transaction refunded";
        });
        return response;
    }
}
