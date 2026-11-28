package com.klef.soa.sdp.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.klef.soa.sdp.client.BidClient;
import com.klef.soa.sdp.dto.AuctionDTO;
import com.klef.soa.sdp.dto.AuctionResponse;
import com.klef.soa.sdp.entity.Auction;
import com.klef.soa.sdp.entity.AuctionStatus;
import com.klef.soa.sdp.exception.ResourceNotFoundException;
import com.klef.soa.sdp.repository.AuctionRepository;

import feign.FeignException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuctionServiceImpl implements AuctionService {

    private final AuctionRepository auctionRepository;
    private final BidClient bidClient;

    @Override
    public AuctionResponse createAuction(AuctionDTO auctionDTO, Long currentUserId, String currentUserRole) {
        if (auctionDTO == null) {
            throw new IllegalArgumentException("Auction request is required");
        }
        if (currentUserId == null) {
            throw new AccessDeniedException("Authenticated user ID is required");
        }

        Long effectiveSellerId = resolveSellerIdForCreate(auctionDTO.getSellerId(), currentUserId, currentUserRole);
        auctionDTO.setSellerId(effectiveSellerId);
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
        return mapToResponse(findAuctionOrThrow(id));
    }

    @Override
    public AuctionResponse updateAuction(Long id, AuctionDTO auctionDTO, Long currentUserId, String currentUserRole) {
        if (auctionDTO == null) {
            throw new IllegalArgumentException("Auction request is required");
        }
        Auction auction = findAuctionOrThrow(id);
        verifyOwnership(auction, currentUserId, currentUserRole);

        if (!isAdmin(currentUserRole)
                && auctionDTO.getSellerId() != null
                && !auctionDTO.getSellerId().equals(auction.getSellerId())) {
            throw new AccessDeniedException("Cannot reassign auction seller");
        }
        if (auctionDTO.getSellerId() == null) {
            auctionDTO.setSellerId(auction.getSellerId());
        }

        validateAuction(auctionDTO);
        copyEditableFields(auctionDTO, auction);
        auction.setUpdatedAt(LocalDateTime.now());
        return mapToResponse(auctionRepository.save(auction));
    }

    @Override
    public void deleteAuction(Long id, Long currentUserId, String currentUserRole) {
        Auction auction = findAuctionOrThrow(id);
        verifyOwnership(auction, currentUserId, currentUserRole);
        auctionRepository.deleteById(id);
    }

    @Override
    @Transactional
    public AuctionResponse cancelAuction(Long id, Long currentUserId, String currentUserRole) {
        Auction auction = findAuctionOrThrow(id);
        verifyOwnership(auction, currentUserId, currentUserRole);

        if (auction.getStatus() == AuctionStatus.CLOSED
                || auction.getStatus() == AuctionStatus.UNSOLD
                || auction.getStatus() == AuctionStatus.CANCELLED
                || auction.getStatus() == AuctionStatus.PAID) {
            throw new IllegalStateException("Cannot cancel auction in status: " + auction.getStatus());
        }
        auction.setStatus(AuctionStatus.CANCELLED);
        auction.setUpdatedAt(LocalDateTime.now());
        return mapToResponse(auctionRepository.save(auction));
    }

    @Override
    @Transactional
    public AuctionResponse closeAuction(Long id, Long currentUserId, String currentUserRole) {
        Auction auction = findAuctionOrThrow(id);
        verifyOwnership(auction, currentUserId, currentUserRole);

        if (auction.getStatus() == AuctionStatus.CLOSED
                || auction.getStatus() == AuctionStatus.UNSOLD
                || auction.getStatus() == AuctionStatus.CANCELLED
                || auction.getStatus() == AuctionStatus.PAID) {
            throw new IllegalStateException("Cannot close auction in status: " + auction.getStatus());
        }
        return mapToResponse(resolveWinnerAndClose(auction));
    }

    @Override
    @Transactional
    public void closeExpiredAuction(Long auctionId) {
        Auction auction = findAuctionOrThrow(auctionId);
        if (auction.getStatus() != AuctionStatus.ACTIVE) {
            return;
        }
        resolveWinnerAndClose(auction);
    }

    @Override
    @Transactional
    public AuctionResponse markAuctionPaid(Long id) {
        Auction auction = findAuctionOrThrow(id);
        if (auction.getStatus() == AuctionStatus.PAID) {
            return mapToResponse(auction);
        }
        if (auction.getStatus() != AuctionStatus.CLOSED) {
            throw new IllegalStateException("Only CLOSED auctions can be marked as PAID; current status: "
                    + auction.getStatus());
        }
        LocalDateTime now = LocalDateTime.now();
        int updated = auctionRepository.markPaid(
                id, AuctionStatus.CLOSED, AuctionStatus.PAID, now);
        if (updated == 0) {
            Auction currentAuction = findAuctionOrThrow(id);
            if (currentAuction.getStatus() == AuctionStatus.PAID) {
                return mapToResponse(currentAuction);
            }
            throw new IllegalStateException("Only CLOSED auctions can be marked as PAID; current status: "
                    + currentAuction.getStatus());
        }
        auction.setStatus(AuctionStatus.PAID);
        auction.setUpdatedAt(now);
        return mapToResponse(auction);
    }

    private Auction resolveWinnerAndClose(Auction auction) {
        try {
            BidClient.BidResponseDto highestBid = bidClient.getHighestBid(auction.getId());
            if (highestBid != null && highestBid.bidderId() != null && highestBid.amount() != null) {
                auction.setWinnerId(highestBid.bidderId());
                auction.setWinningAmount(highestBid.amount());
                auction.setStatus(AuctionStatus.CLOSED);
            } else {
                auction.setStatus(AuctionStatus.UNSOLD);
            }
        } catch (FeignException.NotFound ex) {
            auction.setStatus(AuctionStatus.UNSOLD);
        }
        auction.setUpdatedAt(LocalDateTime.now());
        return auctionRepository.save(auction);
    }

    private Auction findAuctionOrThrow(Long id) {
        return auctionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Auction not found with id: " + id));
    }

    private Long resolveSellerIdForCreate(Long requestedSellerId, Long currentUserId, String currentUserRole) {
        if (isAdmin(currentUserRole)) {
            return requestedSellerId != null ? requestedSellerId : currentUserId;
        }
        if (requestedSellerId != null && !requestedSellerId.equals(currentUserId)) {
            throw new AccessDeniedException("Cannot create auction on behalf of another seller");
        }
        return currentUserId;
    }

    private void verifyOwnership(Auction auction, Long currentUserId, String currentUserRole) {
        if (isAdmin(currentUserRole)) {
            return;
        }
        if (currentUserId == null || !auction.getSellerId().equals(currentUserId)) {
            throw new AccessDeniedException("Only the auction seller or an ADMIN can modify this auction");
        }
    }

    private boolean isAdmin(String role) {
        return role != null && ("ADMIN".equalsIgnoreCase(role) || "ROLE_ADMIN".equalsIgnoreCase(role));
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
                .winnerId(auction.getWinnerId())
                .winningAmount(auction.getWinningAmount())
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
