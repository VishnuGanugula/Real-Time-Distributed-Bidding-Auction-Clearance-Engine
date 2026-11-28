package com.klef.soa.sdp.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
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

import com.klef.soa.sdp.dto.AuctionDTO;
import com.klef.soa.sdp.dto.AuctionResponse;
import com.klef.soa.sdp.entity.Auction;
import com.klef.soa.sdp.entity.AuctionStatus;
import com.klef.soa.sdp.exception.ResourceNotFoundException;
import com.klef.soa.sdp.repository.AuctionRepository;
import com.klef.soa.sdp.service.AuctionServiceImpl;

@ExtendWith(MockitoExtension.class)
class AuctionServiceIntegrationTest {

    @Mock
    private AuctionRepository auctionRepository;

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

        AuctionResponse result = auctionService.createAuction(request);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals(AuctionStatus.SCHEDULED, result.getStatus());
        verify(auctionRepository).save(any(Auction.class));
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
    void testUpdateAuction() {
        Auction existingAuction = auction(1L, "Old Auction");
        when(auctionRepository.findById(1L)).thenReturn(Optional.of(existingAuction));
        when(auctionRepository.save(existingAuction)).thenReturn(existingAuction);

        AuctionResponse result = auctionService.updateAuction(1L, auctionDto("New Auction"));

        assertEquals("New Auction", result.getTitle());
        verify(auctionRepository).save(existingAuction);
    }

    @Test
    void testDeleteAuction() {
        when(auctionRepository.findById(1L)).thenReturn(
                Optional.of(auction(1L, "Laptop Auction")));

        auctionService.deleteAuction(1L);

        verify(auctionRepository).deleteById(1L);
    }

    @Test
    void testDeleteAuctionWhenAuctionDoesNotExist() {
        when(auctionRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> auctionService.deleteAuction(99L));

        verify(auctionRepository, never()).deleteById(99L);
    }

    @Test
    void testCreateAuctionRejectsEndTimeBeforeStartTime() {
        AuctionDTO request = auctionDto("Invalid Auction");
        request.setEndTime(request.getStartTime().minusMinutes(1));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class, () -> auctionService.createAuction(request));

        assertTrue(exception.getMessage().contains("end time"));
    }

    @Test
    void testCreateAuctionReportsExpectedStatus() {
        when(auctionRepository.save(any(Auction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AuctionResponse result = auctionService.createAuction(auctionDto("Laptop Auction"));

        assertEquals(AuctionStatus.SCHEDULED, result.getStatus());
    }

    @Test
    void testCreateAuctionReportsExpectedPrice() {
        when(auctionRepository.save(any(Auction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AuctionResponse result = auctionService.createAuction(auctionDto("Laptop Auction"));

        assertEquals(BigDecimal.valueOf(100), result.getStartingPrice());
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
