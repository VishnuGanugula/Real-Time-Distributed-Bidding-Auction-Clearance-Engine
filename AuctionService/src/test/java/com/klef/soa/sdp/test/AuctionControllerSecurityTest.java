package com.klef.soa.sdp.test;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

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

@WebMvcTest(AuctionController.class)
@Import({SecurityConfig.class, GatewayAuthFilter.class})
@TestPropertySource(properties = "internal.service.secret=test-internal-secret")
class AuctionControllerSecurityTest {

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
                        .header("X-User-Id", "10")
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk());
    }

    @Test
    void markPaidRequiresInternalSecretOrAdminAndForbidsRegularUser() throws Exception {
        mockMvc.perform(patch("/auctions/1/mark-paid")
                        .header("X-User-Id", "10")
                        .header("X-User-Role", "USER"))
                .andExpect(status().isForbidden());

        when(auctionService.markAuctionPaid(1L))
                .thenReturn(AuctionResponse.builder().id(1L).status(AuctionStatus.PAID).build());

        mockMvc.perform(patch("/auctions/1/mark-paid")
                        .header("X-Internal-Secret", "test-internal-secret"))
                .andExpect(status().isOk());
    }
}
