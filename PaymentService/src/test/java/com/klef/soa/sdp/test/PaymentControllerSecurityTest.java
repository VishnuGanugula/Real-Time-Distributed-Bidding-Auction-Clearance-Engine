package com.klef.soa.sdp.test;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import com.klef.soa.sdp.configuration.SecurityConfig;
import com.klef.soa.sdp.controller.PaymentController;
import com.klef.soa.sdp.dto.PaymentResponse;
import com.klef.soa.sdp.entity.PaymentStatus;
import com.klef.soa.sdp.security.JwtFilter;
import com.klef.soa.sdp.security.JwtUtil;
import com.klef.soa.sdp.service.PaymentService;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;

@WebMvcTest(PaymentController.class)
@Import({SecurityConfig.class, JwtFilter.class, JwtUtil.class})
@TestPropertySource(properties = {
        "payment.webhook.secret=test-secret",
        "jwt.secret=mysecretkeymysecretkeymysecretkeymysecretkey123"
})
class PaymentControllerSecurityTest {

    private static final String JWT_SECRET = "mysecretkeymysecretkeymysecretkeymysecretkey123";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PaymentService paymentService;

    @Test
    void refundAndPendingRequireAdminViaStatelessJwt() throws Exception {
        String userJwt = buildJwt(10L, "USER", "access");
        String adminJwt = buildJwt(1L, "ADMIN", "access");

        mockMvc.perform(post("/payments/1/refund")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userJwt))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/payments/pending")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userJwt))
                .andExpect(status().isForbidden());

        when(paymentService.refundPayment(1L))
                .thenReturn(PaymentResponse.builder().paymentId(1L).status("REFUNDED").build());
        when(paymentService.getStuckPendingPayments()).thenReturn(List.of());

        mockMvc.perform(post("/payments/1/refund")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt))
                .andExpect(status().isOk());

        mockMvc.perform(get("/payments/pending")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt))
                .andExpect(status().isOk());
    }

    @Test
    void statusWebhookRequiresValidSecretOrAdminAndUsesEnum() throws Exception {
        mockMvc.perform(patch("/payments/TXN-123/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\",\"amount\":150.00}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(patch("/payments/TXN-123/status")
                        .header("X-Webhook-Secret", "wrong-secret")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\",\"amount\":150.00}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(patch("/payments/TXN-123/status")
                        .header("X-Webhook-Secret", "test-secret")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"NOT_A_STATUS\"}"))
                .andExpect(status().isBadRequest());

        when(paymentService.updatePaymentStatus(eq("TXN-123"), eq(PaymentStatus.COMPLETED), eq(new BigDecimal("150.00"))))
                .thenReturn(PaymentResponse.builder().status("COMPLETED").build());

        mockMvc.perform(patch("/payments/TXN-123/status")
                        .header("X-Webhook-Secret", "test-secret")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\",\"amount\":150.00}"))
                .andExpect(status().isOk());
    }

    @Test
    void createAndGetPaymentExtractPrincipalFromJwt() throws Exception {
        String userJwt = buildJwt(10L, "USER", "access");
        String refreshJwt = buildJwt(10L, "USER", "refresh");

        mockMvc.perform(post("/payments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + refreshJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"auctionId\":2}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/payments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        when(paymentService.createPayment(any(), eq(10L), eq(false)))
                .thenReturn(PaymentResponse.builder().paymentId(1L).status("PENDING").build());
        when(paymentService.getPaymentById(1L, 10L, false))
                .thenReturn(PaymentResponse.builder().paymentId(1L).userId(10L).status("PENDING").build());

        mockMvc.perform(post("/payments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"auctionId\":2,\"currency\":\"INR\",\"paymentMethod\":\"CARD\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/payments/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userJwt))
                .andExpect(status().isOk());
    }

    private String buildJwt(Long userId, String role, String type) {
        return Jwts.builder()
                .setSubject("user@example.com")
                .claim("userId", userId)
                .claim("role", role)
                .claim("type", type)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + 60000))
                .signWith(Keys.hmacShaKeyFor(JWT_SECRET.getBytes(StandardCharsets.UTF_8)), SignatureAlgorithm.HS256)
                .compact();
    }
}
