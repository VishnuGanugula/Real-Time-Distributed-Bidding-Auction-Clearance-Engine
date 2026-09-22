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

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

    public static PaymentRequestBuilder builder() {
        return new PaymentRequestBuilder();
    }

    public static class PaymentRequestBuilder {
        private BigDecimal amount;
        private String currency;
        private String paymentMethod;

        public PaymentRequestBuilder amount(BigDecimal amount) { this.amount = amount; return this; }
        public PaymentRequestBuilder currency(String currency) { this.currency = currency; return this; }
        public PaymentRequestBuilder paymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; return this; }

        public PaymentRequest build() {
            PaymentRequest req = new PaymentRequest();
            req.amount = amount;
            req.currency = currency;
            req.paymentMethod = paymentMethod;
            return req;
        }
    }
}
