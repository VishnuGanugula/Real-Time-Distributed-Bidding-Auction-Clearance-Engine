package com.klef.soa.sdp.service;

import com.klef.soa.sdp.dto.BidDTO;
import com.klef.soa.sdp.entity.Bid;

import java.util.List;

public interface BidService {

    Bid createBid(BidDTO bidDTO);

    List<Bid> getAllBids();

    Bid getBidById(Long id);

    Bid updateBid(Long id, BidDTO bidDTO);

    void deleteBid(Long id);
}
