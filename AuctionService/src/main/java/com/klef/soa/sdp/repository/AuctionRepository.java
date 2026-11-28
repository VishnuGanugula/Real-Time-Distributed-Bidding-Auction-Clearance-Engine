package com.klef.soa.sdp.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.klef.soa.sdp.entity.Auction;
import com.klef.soa.sdp.entity.AuctionStatus;

@Repository
public interface AuctionRepository extends JpaRepository<Auction, Long> {
    List<Auction> findByStatusAndEndTimeBefore(AuctionStatus status, LocalDateTime now);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Auction a
            SET a.status = :paidStatus, a.updatedAt = :updatedAt
            WHERE a.id = :id AND a.status = :closedStatus
            """)
    int markPaid(
            @Param("id") Long id,
            @Param("closedStatus") AuctionStatus closedStatus,
            @Param("paidStatus") AuctionStatus paidStatus,
            @Param("updatedAt") LocalDateTime updatedAt);
}
