package com.klef.soa.sdp.dto;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PaymentResponse
{
	private Long paymentId;
    private BigDecimal amount;
    private String currency;
    private String status;
    private String gatewayTransactionId;
}
