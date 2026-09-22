package com.klef.soa.sdp.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.klef.soa.sdp.dto.PaymentRequest;
import com.klef.soa.sdp.dto.PaymentResponse;
import com.klef.soa.sdp.service.PaymentService;

import jakarta.validation.Valid;

@RestController
@Validated
@RequestMapping("/payment")
public class PaymentController 
{
	@Autowired
	private PaymentService paymentService;

	@GetMapping("/")
	public String home() 
	{
		return "Payment Service Project";
	}

	@PostMapping("/create")
	public ResponseEntity<PaymentResponse> createPayment(@Valid @RequestBody PaymentRequest request)
	{
		return ResponseEntity.status(HttpStatus.CREATED).body(paymentService.createPayment(request));
	}

	@GetMapping("/{id}")
	public ResponseEntity<PaymentResponse> getPaymentById(@PathVariable Long id)
	{
		return ResponseEntity.ok(paymentService.getPaymentById(id));
	}

	@PutMapping("/status")
	public ResponseEntity<PaymentResponse> updatePaymentStatus(
			@RequestParam String gatewayTransactionId, 
			@RequestParam String status)
	{
		return ResponseEntity.ok(paymentService.updatePaymentStatus(gatewayTransactionId, status));
	}

	@PostMapping("/refund/{id}")
	public ResponseEntity<PaymentResponse> refundPayment(@PathVariable Long id)
	{
		return ResponseEntity.ok(paymentService.refundPayment(id));
	}

	@GetMapping("/pending")
	public ResponseEntity<List<PaymentResponse>> getStuckPendingPayments()
	{
		return ResponseEntity.ok(paymentService.getStuckPendingPayments());
	}

	@PostMapping("/checkout")
	public ResponseEntity<PaymentResponse> checkout(@Valid @RequestBody PaymentRequest request)
	{
		return ResponseEntity.status(HttpStatus.CREATED).body(paymentService.checkout(request));
	}

	@PostMapping("/webhook")
	public ResponseEntity<PaymentResponse> handleWebhook(@RequestBody java.util.Map<String, String> payload)
	{
		return ResponseEntity.ok(paymentService.handleWebhook(payload));
	}

	@PostMapping("/winning-bid")
	public ResponseEntity<PaymentResponse> processWinningBid(
			@RequestParam Long auctionId, 
			@RequestParam Long userId, 
			@RequestParam Double amount)
	{
		return ResponseEntity.ok(paymentService.processWinningBid(auctionId, userId, amount));
	}
}

