package com.klef.soa.sdp.test;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.klef.soa.sdp.configuration.SecurityConfig;
import com.klef.soa.sdp.controller.BidController;
import com.klef.soa.sdp.dto.BidResponseDto;
import com.klef.soa.sdp.security.GatewayAuthFilter;
import com.klef.soa.sdp.service.BidService;

@WebMvcTest(BidController.class)
@Import({SecurityConfig.class, GatewayAuthFilter.class})
class BidControllerSecurityTest {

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
                        .header("X-User-Id", "99")
                        .header("X-User-Role", "USER"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/bids/user/42")
                        .header("X-User-Id", "42")
                        .header("X-User-Role", "USER"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/bids/user/42")
                        .header("X-User-Id", "1")
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk());
    }

    @Test
    void placeBidValidatesDto() throws Exception {
        mockMvc.perform(post("/bids")
                        .header("X-User-Id", "42")
                        .header("X-User-Role", "USER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"auctionId\":null,\"amount\":0}"))
                .andExpect(status().isBadRequest());

        when(bidService.placeBid(eq(42L), any())).thenReturn(
                BidResponseDto.builder().bidId(1L).amount(BigDecimal.TEN).build());

        mockMvc.perform(post("/bids")
                        .header("X-User-Id", "42")
                        .header("X-User-Role", "USER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"auctionId\":1,\"amount\":100}"))
                .andExpect(status().isCreated());
    }

    @Test
    void getHighestBidIsPermittedForInternalSchedulerCalls() throws Exception {
        when(bidService.getHighestBid(1L)).thenReturn(
                BidResponseDto.builder().bidId(10L).auctionId(1L).bidderId(42L).amount(BigDecimal.TEN).build());

        mockMvc.perform(get("/bids/1/highest"))
                .andExpect(status().isOk());
    }
}
