package com.klef.soa.sdp.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.klef.soa.sdp.entity.AuctionStatus;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AuctionResponse {

    public AuctionResponse() {
    }

    private Long id;
    private String title;
    private String description;
    private Long sellerId;
    private BigDecimal startingPrice;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private AuctionStatus status;
    private Long winnerId;
    private BigDecimal winningAmount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Long getSellerId() { return sellerId; }
    public void setSellerId(Long sellerId) { this.sellerId = sellerId; }
    public BigDecimal getStartingPrice() { return startingPrice; }
    public void setStartingPrice(BigDecimal startingPrice) { this.startingPrice = startingPrice; }
    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }
    public AuctionStatus getStatus() { return status; }
    public void setStatus(AuctionStatus status) { this.status = status; }
    public Long getWinnerId() { return winnerId; }
    public void setWinnerId(Long winnerId) { this.winnerId = winnerId; }
    public BigDecimal getWinningAmount() { return winningAmount; }
    public void setWinningAmount(BigDecimal winningAmount) { this.winningAmount = winningAmount; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public static AuctionResponseBuilder builder() { return new AuctionResponseBuilder(); }

    public static class AuctionResponseBuilder {
        private final AuctionResponse response = new AuctionResponse();
        public AuctionResponseBuilder id(Long id) { response.id = id; return this; }
        public AuctionResponseBuilder title(String title) { response.title = title; return this; }
        public AuctionResponseBuilder description(String description) { response.description = description; return this; }
        public AuctionResponseBuilder sellerId(Long sellerId) { response.sellerId = sellerId; return this; }
        public AuctionResponseBuilder startingPrice(BigDecimal startingPrice) { response.startingPrice = startingPrice; return this; }
        public AuctionResponseBuilder startTime(LocalDateTime startTime) { response.startTime = startTime; return this; }
        public AuctionResponseBuilder endTime(LocalDateTime endTime) { response.endTime = endTime; return this; }
        public AuctionResponseBuilder status(AuctionStatus status) { response.status = status; return this; }
        public AuctionResponseBuilder winnerId(Long winnerId) { response.winnerId = winnerId; return this; }
        public AuctionResponseBuilder winningAmount(BigDecimal winningAmount) { response.winningAmount = winningAmount; return this; }
        public AuctionResponseBuilder createdAt(LocalDateTime createdAt) { response.createdAt = createdAt; return this; }
        public AuctionResponseBuilder updatedAt(LocalDateTime updatedAt) { response.updatedAt = updatedAt; return this; }
        public AuctionResponse build() { return response; }
    }
}
