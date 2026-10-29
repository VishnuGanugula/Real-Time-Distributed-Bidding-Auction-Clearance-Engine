package com.klef.soa.sdp.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.klef.soa.sdp.dto.AuctionDTO;
import com.klef.soa.sdp.dto.AuctionResponse;
import com.klef.soa.sdp.entity.Auction;
import com.klef.soa.sdp.entity.AuctionStatus;
import com.klef.soa.sdp.exception.ResourceNotFoundException;
import com.klef.soa.sdp.repository.AuctionRepository;

@Service
public class AuctionServiceImpl implements AuctionService {

    private final AuctionRepository auctionRepository;

    public AuctionServiceImpl(AuctionRepository auctionRepository) {
        this.auctionRepository = auctionRepository;
    }

    @Override
    public AuctionResponse createAuction(AuctionDTO auctionDTO) {
        validateAuction(auctionDTO);
        Auction auction = new Auction();
        copyEditableFields(auctionDTO, auction);
        if (auction.getStatus() == null) {
            auction.setStatus(AuctionStatus.SCHEDULED);
        }
        LocalDateTime now = LocalDateTime.now();
        auction.setCreatedAt(now);
        auction.setUpdatedAt(now);
        return mapToResponse(auctionRepository.save(auction));
    }

    @Override
    public List<AuctionResponse> getAllAuctions() {
        return auctionRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public AuctionResponse getAuctionById(Long id) {
        Auction auction = auctionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Auction not found with id: " + id));
        return mapToResponse(auction);
    }

    @Override
    public AuctionResponse updateAuction(Long id, AuctionDTO auctionDTO) {
        validateAuction(auctionDTO);
        Auction auction = auctionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Auction not found with id: " + id));
        copyEditableFields(auctionDTO, auction);
        auction.setUpdatedAt(LocalDateTime.now());
        return mapToResponse(auctionRepository.save(auction));
    }

    @Override
    public void deleteAuction(Long id) {
        auctionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Auction not found with id: " + id));
        auctionRepository.deleteById(id);
    }

    private AuctionResponse mapToResponse(Auction auction) {
        return AuctionResponse.builder()
                .id(auction.getId())
                .title(auction.getTitle())
                .description(auction.getDescription())
                .sellerId(auction.getSellerId())
                .startingPrice(auction.getStartingPrice())
                .startTime(auction.getStartTime())
                .endTime(auction.getEndTime())
                .status(auction.getStatus())
                .createdAt(auction.getCreatedAt())
                .updatedAt(auction.getUpdatedAt())
                .build();
    }

    private void copyEditableFields(AuctionDTO auctionDTO, Auction auction) {
        auction.setTitle(auctionDTO.getTitle());
        auction.setDescription(auctionDTO.getDescription());
        auction.setSellerId(auctionDTO.getSellerId());
        auction.setStartingPrice(auctionDTO.getStartingPrice());
        auction.setStartTime(auctionDTO.getStartTime());
        auction.setEndTime(auctionDTO.getEndTime());
        if (auctionDTO.getStatus() != null) {
            auction.setStatus(auctionDTO.getStatus());
        }
    }

    private void validateAuction(AuctionDTO auctionDTO) {
        if (auctionDTO == null) {
            throw new IllegalArgumentException("Auction request is required");
        }
        if (auctionDTO.getTitle() == null || auctionDTO.getTitle().isBlank()) {
            throw new IllegalArgumentException("Auction title is required");
        }
        if (auctionDTO.getSellerId() == null) {
            throw new IllegalArgumentException("Seller ID is required");
        }
        if (auctionDTO.getStartingPrice() == null
                || auctionDTO.getStartingPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Starting price must be zero or greater");
        }
        if (auctionDTO.getStartTime() == null || auctionDTO.getEndTime() == null) {
            throw new IllegalArgumentException("Auction start and end times are required");
        }
        if (!auctionDTO.getEndTime().isAfter(auctionDTO.getStartTime())) {
            throw new IllegalArgumentException("Auction end time must be after start time");
        }
    }
}
