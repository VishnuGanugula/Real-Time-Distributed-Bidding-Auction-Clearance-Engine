package com.klef.soa.sdp.dto;

import com.klef.soa.sdp.entity.BidStatus;

import java.math.BigDecimal;

public class BidDTO {

    private BigDecimal amount;
    private Long bidderId;
    private Long auctionId;
    private BidStatus status;

    public BidDTO() {
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public Long getBidderId() {
        return bidderId;
    }

    public void setBidderId(Long bidderId) {
        this.bidderId = bidderId;
    }

    public Long getAuctionId() {
        return auctionId;
    }

    public void setAuctionId(Long auctionId) {
        this.auctionId = auctionId;
    }

    public BidStatus getStatus() {
        return status;
    }

    public void setStatus(BidStatus status) {
        this.status = status;
    }
}
