package com.klef.soa.sdp.client;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "BiddingService")
public interface BidClient {

    @GetMapping("/bids/{auctionId}/highest")
    BidResponseDto getHighestBid(@PathVariable("auctionId") Long auctionId);

    record BidResponseDto(
            Long bidId,
            Long auctionId,
            Long bidderId,
            BigDecimal amount,
            String status,
            LocalDateTime timestamp) {}
}
