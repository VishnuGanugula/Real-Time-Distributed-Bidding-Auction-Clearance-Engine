package com.klef.soa.sdp.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentResponse {
    private Long paymentId;
    private Long userId;        // Added
    private Long auctionId;     // Added
    private BigDecimal amount;
    private String currency;
    private String status;
    private String gatewayTransactionId;
    private String message;
}