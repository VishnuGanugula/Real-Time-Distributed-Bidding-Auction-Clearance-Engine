package com.klef.soa.sdp.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.klef.soa.sdp.entity.AuctionStatus;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AuctionResponse {

    private Long id;
    private String title;
    private String description;
    private Long sellerId;
    private BigDecimal startingPrice;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private AuctionStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
