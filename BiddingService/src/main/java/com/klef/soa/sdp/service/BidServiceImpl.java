package com.klef.soa.sdp.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.klef.soa.sdp.client.AuctionClient;
import com.klef.soa.sdp.client.UserClient;
import com.klef.soa.sdp.dto.AuctionDTO;
import com.klef.soa.sdp.dto.BidRequestDto;
import com.klef.soa.sdp.dto.BidResponseDto;
import com.klef.soa.sdp.dto.UserDTO;
import com.klef.soa.sdp.entity.Bid;
import com.klef.soa.sdp.entity.BidStatus;
import com.klef.soa.sdp.exception.ResourceNotFoundException;
import com.klef.soa.sdp.repository.BidRepository;

import feign.FeignException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BidServiceImpl implements BidService {

    private final BidRepository repository;
    private final UserClient userClient;
    private final AuctionClient auctionClient;

    private final ConcurrentHashMap<Long, ReentrantLock> auctionLocks = new ConcurrentHashMap<>();

    @Override
    @Transactional
    public BidResponseDto placeBid(Long userId, BidRequestDto request) {
        if (userId == null) {
            throw new IllegalArgumentException("User ID is required");
        }
        if (request == null || request.getAuctionId() == null || request.getAmount() == null) {
            throw new IllegalArgumentException("Auction ID and bid amount are required");
        }
        if (request.getAmount().signum() <= 0) {
            throw new IllegalArgumentException("Bid amount must be greater than zero");
        }

        // 1. User Check (UserService via Feign)
        UserDTO user = fetchActiveUser(userId);
        if (user == null || !Boolean.TRUE.equals(user.getStatus())) {
            throw new IllegalStateException("Bidder account is inactive or suspended");
        }

        // 2. Auction Check (AuctionService via Feign)
        AuctionDTO auction = fetchAuction(request.getAuctionId());
        if (auction == null || !"ACTIVE".equalsIgnoreCase(auction.getStatus())) {
            throw new IllegalStateException("Auction is not active for bidding");
        }
        if (auction.getEndTime() == null || !LocalDateTime.now().isBefore(auction.getEndTime())) {
            throw new IllegalStateException("Auction bidding window has ended");
        }
        if (userId.equals(auction.getSellerId())) {
            throw new IllegalStateException("Sellers cannot bid on their own auction");
        }

        // 3. Concurrency Lock + Price Check
        ReentrantLock lock = auctionLocks.computeIfAbsent(request.getAuctionId(), id -> new ReentrantLock());
        lock.lock();
        try {
            Optional<Bid> highestBid = repository
                    .findByAuctionIdOrderByAmountDescForUpdate(request.getAuctionId())
                    .stream()
                    .findFirst();

            BigDecimal currentFloor = highestBid
                    .map(Bid::getAmount)
                    .orElse(auction.getStartingPrice());

            if (currentFloor != null && request.getAmount().compareTo(currentFloor) <= 0) {
                throw new IllegalArgumentException(
                        "Bid amount must be greater than current highest bid: " + currentFloor);
            }

            Bid bid = Bid.builder()
                    .bidderId(userId)
                    .auctionId(request.getAuctionId())
                    .amount(request.getAmount())
                    .status(BidStatus.PENDING)
                    .build();

            return toResponse(repository.save(bid));
        } finally {
            lock.unlock();
        }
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

    private UserDTO fetchActiveUser(Long userId) {
        try {
            return userClient.getUserById(userId);
        } catch (FeignException.NotFound ex) {
            throw new ResourceNotFoundException(
                    "No UserService profile is linked to authenticated account id: " + userId
                            + ". Create the profile with POST /users before placing a bid.");
        }
    }

    private AuctionDTO fetchAuction(Long auctionId) {
        try {
            return auctionClient.getAuctionById(auctionId);
        } catch (FeignException.NotFound ex) {
            throw new ResourceNotFoundException("Auction not found with id: " + auctionId);
        }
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
