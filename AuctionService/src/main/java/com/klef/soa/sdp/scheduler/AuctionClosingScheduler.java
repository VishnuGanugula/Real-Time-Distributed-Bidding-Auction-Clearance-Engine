package com.klef.soa.sdp.scheduler;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.klef.soa.sdp.entity.Auction;
import com.klef.soa.sdp.entity.AuctionStatus;
import com.klef.soa.sdp.repository.AuctionRepository;
import com.klef.soa.sdp.service.AuctionService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class AuctionClosingScheduler {

    private final AuctionRepository auctionRepository;
    private final AuctionService auctionService;

    @Scheduled(fixedDelay = 15000)
    public void closeExpiredAuctions() {
        List<Auction> expiredAuctions = auctionRepository
                .findByStatusAndEndTimeBefore(AuctionStatus.ACTIVE, LocalDateTime.now());

        for (Auction auction : expiredAuctions) {
            try {
                auctionService.closeExpiredAuction(auction.getId());
                log.info("Processed expired auction {}", auction.getId());
            } catch (Exception ex) {
                log.error("Failed to close auction {}: {}", auction.getId(), ex.getMessage());
            }
        }
    }
}
