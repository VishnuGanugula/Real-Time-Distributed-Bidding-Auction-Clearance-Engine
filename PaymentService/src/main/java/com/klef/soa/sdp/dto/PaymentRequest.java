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
public class PaymentRequest 
{
	private BigDecimal amount;
    private String currency;
    private String paymentMethod;
}
