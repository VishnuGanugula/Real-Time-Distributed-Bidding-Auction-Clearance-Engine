package com.klef.soa.sdp.controller;

import java.util.List;

import org.springframework.validation.annotation.Validated;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.klef.soa.sdp.dto.PaymentRequest;
import com.klef.soa.sdp.dto.PaymentResponse;
import com.klef.soa.sdp.service.PaymentService;

import lombok.RequiredArgsConstructor;

@RestController
@Validated
@RequiredArgsConstructor
@RequestMapping("/payment")
public class PaymentController 
{
	private final PaymentService paymentService;

	@GetMapping("/")
	public String home() 
	{
		return "Payment Service Project";
	}

	@PostMapping
	public ResponseEntity<PaymentResponse> createPayment(@RequestBody PaymentRequest request)
	{
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(paymentService.createPayment(request));
	}

	@GetMapping("/{paymentId}")
	public ResponseEntity<PaymentResponse> getPaymentById(@PathVariable Long paymentId)
	{
		return ResponseEntity.ok(paymentService.getPaymentById(paymentId));
	}

	@PatchMapping("/{gatewayTransactionId}/status")
	public ResponseEntity<PaymentResponse> updatePaymentStatus(
			@PathVariable String gatewayTransactionId,
			@RequestParam String status)
	{
		return ResponseEntity.ok(
				paymentService.updatePaymentStatus(gatewayTransactionId, status));
	}

	@PostMapping("/{paymentId}/refund")
	public ResponseEntity<PaymentResponse> refundPayment(@PathVariable Long paymentId)
	{
		return ResponseEntity.ok(paymentService.refundPayment(paymentId));
	}

	@GetMapping("/pending")
	public ResponseEntity<List<PaymentResponse>> getPendingPayments()
	{
		return ResponseEntity.ok(paymentService.getStuckPendingPayments());
	}
}
