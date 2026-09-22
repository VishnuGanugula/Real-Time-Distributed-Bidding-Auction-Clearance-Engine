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
public class PaymentRequest {
    private Long userId;        // Added to link payment to user
    private Long auctionId;     // Added to link payment to auction
    private BigDecimal amount;
    private String currency;
    private String paymentMethod;
}