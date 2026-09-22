package com.klef.soa.sdp.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.klef.soa.sdp.dto.BidResponseDto;

import java.util.List;

@FeignClient(name = "BiddingService")
public interface BiddingClient 
{

    @GetMapping("/bids/{auctionId}/highest")
    BidResponseDto getHighestBid(@PathVariable("auctionId") Long auctionId);

    @GetMapping("/bids/user/{userId}")
    List<BidResponseDto> getUserBids(@PathVariable("userId") Long userId);
}