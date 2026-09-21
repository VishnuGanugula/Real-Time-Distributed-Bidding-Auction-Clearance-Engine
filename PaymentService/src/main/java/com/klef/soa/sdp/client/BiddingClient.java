package com.klef.soa.sdp.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.klef.soa.sdp.dto.BidDTO;

import java.util.List;

@FeignClient(name = "BiddingService")
public interface BiddingClient 
{

    // Used by Auction Service to determine the winner when the timer expires
    @GetMapping("/bids/{auctionId}/highest")
    BidDTO getHighestBid(@PathVariable("auctionId") Long auctionId);

    // Used by the User Dashboard to show active participation
    @GetMapping("/bids/user/{userId}")
    List<BidDTO> getUserBids(@PathVariable("userId") Long userId);
}