package com.klef.soa.sdp.test;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.klef.soa.sdp.configuration.SecurityConfig;
import com.klef.soa.sdp.controller.AuctionController;
import com.klef.soa.sdp.dto.AuctionResponse;
import com.klef.soa.sdp.entity.AuctionStatus;
import com.klef.soa.sdp.security.GatewayAuthFilter;
import com.klef.soa.sdp.service.AuctionService;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;

@WebMvcTest(AuctionController.class)
@Import({SecurityConfig.class, GatewayAuthFilter.class})
@TestPropertySource(properties = {
        "internal.service.secret=test-internal-secret",
        "jwt.secret=test-jwt-secret-which-is-long-enough-123456"
})
class AuctionControllerSecurityTest {

    private static final String JWT_SECRET = "test-jwt-secret-which-is-long-enough-123456";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuctionService auctionService;

    @Test
    void getAllAuctionsIsPublic() throws Exception {
        when(auctionService.getAllAuctions()).thenReturn(List.of());

        mockMvc.perform(get("/auctions"))
                .andExpect(status().isOk());
    }

    @Test
    void createAuctionRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/auctions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void cancelAuctionPropagatesHeadersToService() throws Exception {
        AuctionResponse response = AuctionResponse.builder().id(1L).status(AuctionStatus.CANCELLED).build();
        when(auctionService.cancelAuction(eq(1L), eq(10L), eq("ADMIN"))).thenReturn(response);

        mockMvc.perform(patch("/auctions/1/cancel")
                        .header("Authorization", bearerToken(10L, "ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void markPaidRequiresInternalSecretOrAdminAndForbidsRegularUser() throws Exception {
        mockMvc.perform(put("/auctions/1/mark-paid")
                        .header("Authorization", bearerToken(10L, "USER")))
                .andExpect(status().isForbidden());

        when(auctionService.markAuctionPaid(1L))
                .thenReturn(AuctionResponse.builder().id(1L).status(AuctionStatus.PAID).build());

        mockMvc.perform(put("/auctions/1/mark-paid")
                        .header("X-Internal-Secret", "test-internal-secret"))
                .andExpect(status().isOk());
    }

    private String bearerToken(Long userId, String role) {
        SecretKey key = Keys.hmacShaKeyFor(JWT_SECRET.getBytes(StandardCharsets.UTF_8));
        String token = Jwts.builder()
                .setSubject("user" + userId + "@example.com")
                .claim("userId", userId)
                .claim("role", role)
                .claim("type", "access")
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
        return "Bearer " + token;
    }
}
