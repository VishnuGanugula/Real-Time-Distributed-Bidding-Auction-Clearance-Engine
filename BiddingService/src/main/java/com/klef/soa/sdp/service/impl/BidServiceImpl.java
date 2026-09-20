package com.klef.soa.sdp.service.impl;

import com.klef.soa.sdp.dto.BidDTO;
import com.klef.soa.sdp.entity.Bid;
import com.klef.soa.sdp.exception.ResourceNotFoundException;
import com.klef.soa.sdp.repository.BidRepository;
import com.klef.soa.sdp.service.BidService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class BidServiceImpl implements BidService {

    private final BidRepository repository;

    public BidServiceImpl(BidRepository repository) {
        this.repository = repository;
    }

    @Override
    public Bid createBid(BidDTO bidDTO) {
        Bid bid = new Bid();
        bid.setAmount(bidDTO.getAmount());
        bid.setBidderId(bidDTO.getBidderId());
        bid.setAuctionId(bidDTO.getAuctionId());
        bid.setStatus(bidDTO.getStatus());
        return repository.save(bid);
    }

    @Override
    public List<Bid> getAllBids() {
        return repository.findAll();
    }

    @Override
    public Bid getBidById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bid not found with id: " + id));
    }

    @Override
    public Bid updateBid(Long id, BidDTO bidDTO) {
        Bid bid = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bid not found with id: " + id));

        bid.setAmount(bidDTO.getAmount());
        bid.setBidderId(bidDTO.getBidderId());
        bid.setAuctionId(bidDTO.getAuctionId());
        bid.setStatus(bidDTO.getStatus());

        return repository.save(bid);
    }

    @Override
    public void deleteBid(Long id) {
        if (!repository.existsById(id)) {
            throw new ResourceNotFoundException("Bid not found with id: " + id);
        }
        repository.deleteById(id);
    }
}
