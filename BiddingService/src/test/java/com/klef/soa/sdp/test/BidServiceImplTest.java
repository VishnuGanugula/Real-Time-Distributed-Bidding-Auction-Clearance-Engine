package com.klef.soa.sdp.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.klef.soa.sdp.client.AuctionClient;
import com.klef.soa.sdp.client.UserClient;
import com.klef.soa.sdp.dto.AuctionDTO;
import com.klef.soa.sdp.dto.BidRequestDto;
import com.klef.soa.sdp.dto.BidResponseDto;
import com.klef.soa.sdp.dto.UserDTO;
import com.klef.soa.sdp.entity.Bid;
import com.klef.soa.sdp.entity.BidStatus;
import com.klef.soa.sdp.repository.BidRepository;
import com.klef.soa.sdp.service.BidServiceImpl;

@ExtendWith(MockitoExtension.class)
class BidServiceImplTest {

    @Mock
    private BidRepository bidRepository;

    @Mock
    private UserClient userClient;

    @Mock
    private AuctionClient auctionClient;

    @InjectMocks
    private BidServiceImpl bidService;

    @Test
    void placeBidRejectsInactiveUser() {
        when(userClient.getUserById(10L)).thenReturn(UserDTO.builder().id(10L).status(false).build());

        assertThrows(IllegalStateException.class,
                () -> bidService.placeBid(10L, new BidRequestDto(1L, new BigDecimal("500"))));
        verify(bidRepository, never()).save(any());
    }

    @Test
    void placeBidRejectsSellerBiddingOnOwnAuction() {
        when(userClient.getUserById(10L)).thenReturn(UserDTO.builder().id(10L).status(true).build());
        when(auctionClient.getAuctionById(1L)).thenReturn(AuctionDTO.builder()
                .id(1L).sellerId(10L).status("ACTIVE").startingPrice(new BigDecimal("100"))
                .endTime(LocalDateTime.now().plusHours(1)).build());

        assertThrows(IllegalStateException.class,
                () -> bidService.placeBid(10L, new BidRequestDto(1L, new BigDecimal("500"))));
        verify(bidRepository, never()).save(any());
    }

    @Test
    void placeBidRejectsExpiredOrNonActiveAuction() {
        when(userClient.getUserById(20L)).thenReturn(UserDTO.builder().id(20L).status(true).build());
        when(auctionClient.getAuctionById(1L)).thenReturn(AuctionDTO.builder()
                .id(1L).sellerId(10L).status("CLOSED").startingPrice(new BigDecimal("100"))
                .endTime(LocalDateTime.now().plusHours(1)).build());

        assertThrows(IllegalStateException.class,
                () -> bidService.placeBid(20L, new BidRequestDto(1L, new BigDecimal("500"))));
    }

    @Test
    void placeBidRejectsAmountNotHigherThanCurrentHighest() {
        when(userClient.getUserById(20L)).thenReturn(UserDTO.builder().id(20L).status(true).build());
        when(auctionClient.getAuctionById(1L)).thenReturn(AuctionDTO.builder()
                .id(1L).sellerId(10L).status("ACTIVE").startingPrice(new BigDecimal("100"))
                .endTime(LocalDateTime.now().plusHours(1)).build());
        when(bidRepository.findByAuctionIdOrderByAmountDescForUpdate(1L))
                .thenReturn(List.of(Bid.builder().id(5L).auctionId(1L).bidderId(15L).amount(new BigDecimal("500")).build()));

        assertThrows(IllegalArgumentException.class,
                () -> bidService.placeBid(20L, new BidRequestDto(1L, new BigDecimal("500"))));
    }

    @Test
    void placeBidSucceedsWhenAllChecksPass() {
        when(userClient.getUserById(20L)).thenReturn(UserDTO.builder().id(20L).status(true).build());
        when(auctionClient.getAuctionById(1L)).thenReturn(AuctionDTO.builder()
                .id(1L).sellerId(10L).status("ACTIVE").startingPrice(new BigDecimal("100"))
                .endTime(LocalDateTime.now().plusHours(1)).build());
        when(bidRepository.findByAuctionIdOrderByAmountDescForUpdate(1L)).thenReturn(List.of());
        when(bidRepository.save(any(Bid.class))).thenAnswer(inv -> {
            Bid b = inv.getArgument(0);
            b.setId(99L);
            return b;
        });

        BidResponseDto response = bidService.placeBid(20L, new BidRequestDto(1L, new BigDecimal("250")));

        assertEquals(99L, response.getBidId());
        assertEquals(new BigDecimal("250"), response.getAmount());
        assertEquals(BidStatus.PENDING.name(), response.getStatus());
    }
}
