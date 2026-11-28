package com.klef.soa.sdp.test;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import com.klef.soa.sdp.configuration.SecurityConfig;
import com.klef.soa.sdp.controller.BidController;
import com.klef.soa.sdp.dto.BidResponseDto;
import com.klef.soa.sdp.security.GatewayAuthFilter;
import com.klef.soa.sdp.service.BidService;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;

@WebMvcTest(BidController.class)
@Import({SecurityConfig.class, GatewayAuthFilter.class})
@TestPropertySource(properties = "jwt.secret=test-jwt-secret-which-is-long-enough-123456")
class BidControllerSecurityTest {

    private static final String JWT_SECRET = "test-jwt-secret-which-is-long-enough-123456";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BidService bidService;

    @Test
    void getBidsByUserAllowsOwnerOrAdminAndForbidsOthers() throws Exception {
        when(bidService.getBidsByBidderId(42L)).thenReturn(List.of());

        mockMvc.perform(get("/bids/user/42"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/bids/user/42")
                        .header("Authorization", bearerToken(99L, "USER")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/bids/user/42")
                        .header("Authorization", bearerToken(42L, "USER")))
                .andExpect(status().isOk());

        mockMvc.perform(get("/bids/user/42")
                        .header("Authorization", bearerToken(1L, "ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void placeBidValidatesDto() throws Exception {
        mockMvc.perform(post("/bids")
                        .header("Authorization", bearerToken(42L, "USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"auctionId\":null,\"amount\":0}"))
                .andExpect(status().isBadRequest());

        when(bidService.placeBid(eq(42L), any())).thenReturn(
                BidResponseDto.builder().bidId(1L).amount(BigDecimal.TEN).build());

        mockMvc.perform(post("/bids")
                        .header("Authorization", bearerToken(42L, "USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"auctionId\":1,\"amount\":100}"))
                .andExpect(status().isCreated());
    }

    @Test
    void adminCanPlaceBidForTheRequestedBidderButUserCannotImpersonate() throws Exception {
        when(bidService.placeBid(eq(7L), any())).thenReturn(
                BidResponseDto.builder().bidId(1L).bidderId(7L).amount(BigDecimal.TEN).build());

        mockMvc.perform(post("/bids")
                        .header("Authorization", bearerToken(1L, "ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bidderId\":7,\"auctionId\":1,\"amount\":100}"))
                .andExpect(status().isCreated());
        verify(bidService).placeBid(eq(7L), any());

        mockMvc.perform(post("/bids")
                        .header("Authorization", bearerToken(42L, "USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bidderId\":7,\"auctionId\":1,\"amount\":100}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void getHighestBidIsPermittedForInternalSchedulerCalls() throws Exception {
        when(bidService.getHighestBid(1L)).thenReturn(
                BidResponseDto.builder().bidId(10L).auctionId(1L).bidderId(42L).amount(BigDecimal.TEN).build());

        mockMvc.perform(get("/bids/1/highest"))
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
