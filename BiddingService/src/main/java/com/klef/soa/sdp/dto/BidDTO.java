package com.klef.soa.sdp.dto;

import com.klef.soa.sdp.entity.BidStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BidDTO {
    private BigDecimal amount;
    private Long bidderId;
    private Long auctionId;
    private BidStatus status;
}