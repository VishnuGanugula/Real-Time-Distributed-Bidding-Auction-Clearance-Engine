package com.klef.soa.sdp.service;

import java.util.List;

import com.klef.soa.sdp.dto.AuctionDTO;
import com.klef.soa.sdp.dto.AuctionResponse;

public interface AuctionService {

    AuctionResponse createAuction(AuctionDTO auctionDTO, Long currentUserId, String currentUserRole);

    List<AuctionResponse> getAllAuctions();

    AuctionResponse getAuctionById(Long id);

    AuctionResponse updateAuction(Long id, AuctionDTO auctionDTO, Long currentUserId, String currentUserRole);

    void deleteAuction(Long id, Long currentUserId, String currentUserRole);

    AuctionResponse cancelAuction(Long id, Long currentUserId, String currentUserRole);

    AuctionResponse closeAuction(Long id, Long currentUserId, String currentUserRole);

    void closeExpiredAuction(Long auctionId);

    AuctionResponse markAuctionPaid(Long id);
}
