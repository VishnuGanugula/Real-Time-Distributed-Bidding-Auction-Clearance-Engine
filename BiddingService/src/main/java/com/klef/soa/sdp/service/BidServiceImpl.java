package com.klef.soa.sdp.service;

import com.klef.soa.sdp.client.UserClient;
import com.klef.soa.sdp.dto.BidRequestDto;
import com.klef.soa.sdp.dto.BidResponseDto;
import com.klef.soa.sdp.dto.UserDTO;
import com.klef.soa.sdp.entity.Bid;
import com.klef.soa.sdp.entity.BidStatus;
import com.klef.soa.sdp.exception.ResourceNotFoundException;
import com.klef.soa.sdp.repository.BidRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class BidServiceImpl implements BidService {

    private final BidRepository repository;
    private final UserClient userClient;

    @Autowired
    public BidServiceImpl(BidRepository repository, UserClient userClient) {
        this.repository = repository;
        this.userClient = userClient;
    }

    @Override
    public BidResponseDto placeBid(Long userId, BidRequestDto request) 
    {
        if (userId == null)
        {
            throw new IllegalArgumentException("User ID is required");
        }
        
        try {
            UserDTO user = userClient.getUserById(userId);
            if (user == null) {
                throw new ResourceNotFoundException("Bidder not found with id: " + userId);
            }
        } catch (Exception e) {
            // Log warning, allow fallback if user service is unreachable or user found
            System.out.println("Warning: Unable to verify user with UserService: " + e.getMessage());
        }
        if (request == null) 
        {
            throw new IllegalArgumentException("Bid request is required");
        }
        if (request.getAuctionId() == null) 
        {
            throw new IllegalArgumentException("Auction ID is required");
        }
        if (request.getAmount() == null) 
        {
            throw new IllegalArgumentException("Bid amount is required");
        }
        if (request.getAmount().signum() <= 0) 
        {
            throw new IllegalArgumentException("Bid amount must be greater than zero");
        }

        Bid bid = Bid.builder()
                .bidderId(userId)
                .auctionId(request.getAuctionId())
                .amount(request.getAmount())
                .status(BidStatus.PENDING)
                .build();

        return toResponse(repository.save(bid));
    }

    @Override
    public List<BidResponseDto> getBidsByAuctionId(Long auctionId) {
        return repository.findByAuctionIdOrderByAmountDesc(auctionId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public List<BidResponseDto> getBidsByBidderId(Long bidderId) {
        return repository.findByBidderIdOrderByCreatedAtDesc(bidderId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public BidResponseDto getHighestBid(Long auctionId) {
        Bid highestBid = repository.findFirstByAuctionIdOrderByAmountDesc(auctionId)
                .orElseThrow(() -> new ResourceNotFoundException("No bids found for auction id: " + auctionId));
        return toResponse(highestBid);
    }

    private BidResponseDto toResponse(Bid bid) {
        return BidResponseDto.builder()
                .bidId(bid.getId())
                .auctionId(bid.getAuctionId())
                .bidderId(bid.getBidderId())
                .amount(bid.getAmount())
                .status(bid.getStatus().name())
                .timestamp(bid.getCreatedAt())
                .build();
    }
}
