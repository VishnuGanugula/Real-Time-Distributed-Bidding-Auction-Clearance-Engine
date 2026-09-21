package com.klef.soa.sdp.service;

import com.klef.soa.sdp.dto.BidRequestDto;
import com.klef.soa.sdp.dto.BidResponseDto;

import java.util.List;

public interface BidService {

    BidResponseDto placeBid(Long userId, BidRequestDto request);

    List<BidResponseDto> getBidsByAuctionId(Long auctionId);

    List<BidResponseDto> getBidsByBidderId(Long bidderId);

    BidResponseDto getHighestBid(Long auctionId);
}
