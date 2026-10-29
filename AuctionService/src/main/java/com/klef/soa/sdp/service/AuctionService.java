package com.klef.soa.sdp.service;

import java.util.List;

import com.klef.soa.sdp.dto.AuctionDTO;
import com.klef.soa.sdp.dto.AuctionResponse;

public interface AuctionService {

    AuctionResponse createAuction(AuctionDTO auctionDTO);

    List<AuctionResponse> getAllAuctions();

    AuctionResponse getAuctionById(Long id);

    AuctionResponse updateAuction(Long id, AuctionDTO auctionDTO);

    void deleteAuction(Long id);
}
