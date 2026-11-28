package com.klef.soa.sdp.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.klef.soa.sdp.dto.PaymentRequest;
import com.klef.soa.sdp.dto.PaymentResponse;
import com.klef.soa.sdp.dto.PaymentStatusUpdateRequest;
import com.klef.soa.sdp.service.PaymentService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@Validated
@RequiredArgsConstructor
@Tag(name = "Payments", description = "Create and manage auction payments")
@RequestMapping("/payments")
public class PaymentController {

    private final PaymentService paymentService;

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @Operation(summary = "Create payment", description = "Create a payment for a closed auction the user won.")
    @PostMapping
    public ResponseEntity<PaymentResponse> createPayment(
            @Valid @RequestBody PaymentRequest request,
            Authentication authentication) {
        Long currentUserId = Long.parseLong(authentication.getName());
        boolean isAdmin = hasAdminRole(authentication);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(paymentService.createPayment(request, currentUserId, isAdmin));
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @Operation(summary = "Display payment by ID", description = "Return a payment owned by the user or an admin.")
    @GetMapping("/{paymentId}")
    public ResponseEntity<PaymentResponse> getPaymentById(
            @PathVariable Long paymentId,
            Authentication authentication) {
        Long currentUserId = Long.parseLong(authentication.getName());
        boolean isAdmin = hasAdminRole(authentication);
        return ResponseEntity.ok(paymentService.getPaymentById(paymentId, currentUserId, isAdmin));
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'WEBHOOK')")
    @Operation(summary = "Update payment status", description = "Apply a verified payment gateway status callback.")
    @PatchMapping("/{gatewayTransactionId}/status")
    public ResponseEntity<PaymentResponse> updatePaymentStatus(
            @PathVariable String gatewayTransactionId,
            @Valid @RequestBody PaymentStatusUpdateRequest request) {
        return ResponseEntity.ok(
                paymentService.updatePaymentStatus(
                        gatewayTransactionId, request.getStatus(), request.getAmount()));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Refund payment", description = "Refund a completed payment. Admin access is required.")
    @PostMapping("/{paymentId}/refund")
    public ResponseEntity<PaymentResponse> refundPayment(@PathVariable Long paymentId) {
        return ResponseEntity.ok(paymentService.refundPayment(paymentId));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Display pending payments", description = "Return pending payments. Admin access is required.")
    @GetMapping("/pending")
    public ResponseEntity<List<PaymentResponse>> getPendingPayments() {
        return ResponseEntity.ok(paymentService.getStuckPendingPayments());
    }

    private boolean hasAdminRole(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }
}
