package com.klef.soa.sdp.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import com.klef.soa.sdp.client.BidClient;
import com.klef.soa.sdp.dto.AuctionDTO;
import com.klef.soa.sdp.dto.AuctionResponse;
import com.klef.soa.sdp.entity.Auction;
import com.klef.soa.sdp.entity.AuctionStatus;
import com.klef.soa.sdp.exception.ResourceNotFoundException;
import com.klef.soa.sdp.repository.AuctionRepository;
import com.klef.soa.sdp.scheduler.AuctionClosingScheduler;
import com.klef.soa.sdp.service.AuctionService;
import com.klef.soa.sdp.service.AuctionServiceImpl;

import feign.FeignException;
import feign.Request;
import feign.RequestTemplate;

@ExtendWith(MockitoExtension.class)
class AuctionServiceIntegrationTest {

    @Mock
    private AuctionRepository auctionRepository;

    @Mock
    private BidClient bidClient;

    @InjectMocks
    private AuctionServiceImpl auctionService;

    @Test
    void testCreateAuction() {
        AuctionDTO request = auctionDto("Laptop Auction");
        when(auctionRepository.save(any(Auction.class))).thenAnswer(invocation -> {
            Auction auction = invocation.getArgument(0);
            auction.setId(1L);
            return auction;
        });

        AuctionResponse result = auctionService.createAuction(request, 10L, "USER");

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals(AuctionStatus.SCHEDULED, result.getStatus());
        verify(auctionRepository).save(any(Auction.class));
    }

    @Test
    void testCreateAuctionRejectsSpoofedSellerIdForUser() {
        AuctionDTO request = auctionDto("Laptop Auction");

        assertThrows(AccessDeniedException.class,
                () -> auctionService.createAuction(request, 99L, "USER"));
    }

    @Test
    void testGetAllAuctions() {
        when(auctionRepository.findAll()).thenReturn(List.of(auction(1L, "Laptop Auction")));

        List<AuctionResponse> result = auctionService.getAllAuctions();

        assertEquals(1, result.size());
        assertEquals("Laptop Auction", result.get(0).getTitle());
    }

    @Test
    void testGetAuctionById() {
        when(auctionRepository.findById(1L)).thenReturn(
                Optional.of(auction(1L, "Laptop Auction")));

        AuctionResponse result = auctionService.getAuctionById(1L);

        assertEquals(1L, result.getId());
        assertEquals(BigDecimal.valueOf(100), result.getStartingPrice());
    }

    @Test
    void testGetAuctionByIdWhenAuctionDoesNotExist() {
        when(auctionRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> auctionService.getAuctionById(99L));
    }

    @Test
    void testUpdateAuctionByOwner() {
        Auction existingAuction = auction(1L, "Old Auction");
        when(auctionRepository.findById(1L)).thenReturn(Optional.of(existingAuction));
        when(auctionRepository.save(existingAuction)).thenReturn(existingAuction);

        AuctionResponse result = auctionService.updateAuction(1L, auctionDto("New Auction"), 10L, "USER");

        assertEquals("New Auction", result.getTitle());
        verify(auctionRepository).save(existingAuction);
    }

    @Test
    void testUpdateAuctionRejectedForNonOwner() {
        Auction existingAuction = auction(1L, "Old Auction");
        when(auctionRepository.findById(1L)).thenReturn(Optional.of(existingAuction));

        assertThrows(AccessDeniedException.class,
                () -> auctionService.updateAuction(1L, auctionDto("New Auction"), 99L, "USER"));
    }

    @Test
    void testDeleteAuctionByAdmin() {
        when(auctionRepository.findById(1L)).thenReturn(
                Optional.of(auction(1L, "Laptop Auction")));

        auctionService.deleteAuction(1L, 999L, "ADMIN");

        verify(auctionRepository).deleteById(1L);
    }

    @Test
    void testDeleteAuctionRejectedForNonOwner() {
        when(auctionRepository.findById(1L)).thenReturn(
                Optional.of(auction(1L, "Laptop Auction")));

        assertThrows(AccessDeniedException.class,
                () -> auctionService.deleteAuction(1L, 99L, "USER"));
        verify(auctionRepository, never()).deleteById(1L);
    }

    @Test
    void testDeleteAuctionWhenAuctionDoesNotExist() {
        when(auctionRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> auctionService.deleteAuction(99L, 10L, "USER"));

        verify(auctionRepository, never()).deleteById(99L);
    }

    @Test
    void testCancelAuctionByAdminForceCancels() {
        Auction existingAuction = auction(1L, "Laptop Auction");
        existingAuction.setStatus(AuctionStatus.ACTIVE);
        when(auctionRepository.findById(1L)).thenReturn(Optional.of(existingAuction));
        when(auctionRepository.save(existingAuction)).thenReturn(existingAuction);

        AuctionResponse result = auctionService.cancelAuction(1L, 999L, "ADMIN");

        assertEquals(AuctionStatus.CANCELLED, result.getStatus());
    }

    @Test
    void testCloseAuctionByOwnerSnapshotsWinner() {
        Auction existingAuction = auction(1L, "Laptop Auction");
        existingAuction.setStatus(AuctionStatus.ACTIVE);
        when(auctionRepository.findById(1L)).thenReturn(Optional.of(existingAuction));
        when(bidClient.getHighestBid(1L)).thenReturn(
                new BidClient.BidResponseDto(50L, 1L, 77L, BigDecimal.valueOf(1250), "PENDING", LocalDateTime.now()));
        when(auctionRepository.save(existingAuction)).thenReturn(existingAuction);

        AuctionResponse result = auctionService.closeAuction(1L, 10L, "USER");

        assertEquals(AuctionStatus.CLOSED, result.getStatus());
        assertEquals(77L, result.getWinnerId());
        assertEquals(BigDecimal.valueOf(1250), result.getWinningAmount());
    }

    @Test
    void testCloseExpiredAuctionMarksUnsoldWhenNoBidsFound() {
        Auction existingAuction = auction(1L, "Laptop Auction");
        existingAuction.setStatus(AuctionStatus.ACTIVE);
        when(auctionRepository.findById(1L)).thenReturn(Optional.of(existingAuction));
        Request dummyRequest = Request.create(Request.HttpMethod.GET, "/bids/1/highest",
                java.util.Map.of(), null, new RequestTemplate());
        when(bidClient.getHighestBid(1L)).thenThrow(new FeignException.NotFound("No bids", dummyRequest, null, null));
        when(auctionRepository.save(existingAuction)).thenReturn(existingAuction);

        auctionService.closeExpiredAuction(1L);

        assertEquals(AuctionStatus.UNSOLD, existingAuction.getStatus());
    }

    @Test
    void testSchedulerContinuesOnIndividualAuctionFailure() {
        Auction a1 = auction(1L, "Auction 1");
        Auction a2 = auction(2L, "Auction 2");
        AuctionService serviceMock = org.mockito.Mockito.mock(AuctionService.class);
        when(auctionRepository.findByStatusAndEndTimeBefore(
                org.mockito.ArgumentMatchers.eq(AuctionStatus.ACTIVE), any(LocalDateTime.class)))
                .thenReturn(List.of(a1, a2));
        org.mockito.Mockito.doThrow(new RuntimeException("BiddingService down"))
                .when(serviceMock).closeExpiredAuction(1L);

        AuctionClosingScheduler scheduler = new AuctionClosingScheduler(auctionRepository, serviceMock);
        scheduler.closeExpiredAuctions();

        verify(serviceMock).closeExpiredAuction(1L);
        verify(serviceMock).closeExpiredAuction(2L);
    }

    @Test
    void testMarkAuctionPaidFromClosed() {
        Auction existingAuction = auction(1L, "Laptop Auction");
        existingAuction.setStatus(AuctionStatus.CLOSED);
        when(auctionRepository.findById(1L)).thenReturn(Optional.of(existingAuction));
        when(auctionRepository.markPaid(
                eq(1L), eq(AuctionStatus.CLOSED), eq(AuctionStatus.PAID), any(LocalDateTime.class)))
                .thenReturn(1);

        AuctionResponse result = auctionService.markAuctionPaid(1L);

        assertEquals(AuctionStatus.PAID, result.getStatus());
        verify(auctionRepository).markPaid(
                eq(1L), eq(AuctionStatus.CLOSED), eq(AuctionStatus.PAID), any(LocalDateTime.class));
    }

    @Test
    void testMarkAuctionPaidRejectsActiveAuction() {
        Auction existingAuction = auction(1L, "Laptop Auction");
        existingAuction.setStatus(AuctionStatus.ACTIVE);
        when(auctionRepository.findById(1L)).thenReturn(Optional.of(existingAuction));

        assertThrows(IllegalStateException.class, () -> auctionService.markAuctionPaid(1L));
    }

    @Test
    void testCreateAuctionRejectsEndTimeBeforeStartTime() {
        AuctionDTO request = auctionDto("Invalid Auction");
        request.setEndTime(request.getStartTime().minusMinutes(1));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> auctionService.createAuction(request, 10L, "USER"));

        assertTrue(exception.getMessage().contains("end time"));
    }

    private AuctionDTO auctionDto(String title) {
        LocalDateTime start = LocalDateTime.now().plusHours(1);
        return AuctionDTO.builder()
                .title(title)
                .description("Test auction")
                .sellerId(10L)
                .startingPrice(BigDecimal.valueOf(100))
                .startTime(start)
                .endTime(start.plusHours(2))
                .build();
    }

    private Auction auction(Long id, String title) {
        LocalDateTime start = LocalDateTime.now().plusHours(1);
        Auction auction = new Auction();
        auction.setId(id);
        auction.setTitle(title);
        auction.setDescription("Test auction");
        auction.setSellerId(10L);
        auction.setStartingPrice(BigDecimal.valueOf(100));
        auction.setStartTime(start);
        auction.setEndTime(start.plusHours(2));
        auction.setStatus(AuctionStatus.SCHEDULED);
        auction.setCreatedAt(LocalDateTime.now());
        auction.setUpdatedAt(LocalDateTime.now());
        return auction;
    }
}
