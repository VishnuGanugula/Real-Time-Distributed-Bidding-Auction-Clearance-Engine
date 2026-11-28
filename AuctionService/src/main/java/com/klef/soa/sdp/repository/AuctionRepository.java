package com.klef.soa.sdp.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.klef.soa.sdp.entity.Auction;
import com.klef.soa.sdp.entity.AuctionStatus;

@Repository
public interface AuctionRepository extends JpaRepository<Auction, Long> {
    List<Auction> findByStatusAndEndTimeBefore(AuctionStatus status, LocalDateTime now);
}
