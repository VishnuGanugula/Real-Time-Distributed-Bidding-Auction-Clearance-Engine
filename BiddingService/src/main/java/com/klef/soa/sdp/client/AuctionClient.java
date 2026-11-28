package com.klef.soa.sdp.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.klef.soa.sdp.dto.AuctionDTO;

@FeignClient(name = "auction-service")
public interface AuctionClient {

    @GetMapping("/auctions/{auctionId}")
    AuctionDTO getAuctionById(@PathVariable("auctionId") Long auctionId);
}
