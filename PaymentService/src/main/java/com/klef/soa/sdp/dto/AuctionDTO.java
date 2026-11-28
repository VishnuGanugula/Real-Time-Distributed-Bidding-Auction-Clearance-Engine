package com.klef.soa.sdp.dto;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AuctionDTO {
    private Long id;
    private String title;
    private Long sellerId;
    private BigDecimal startingPrice;
    private String status;
    private Long winnerId;
    private BigDecimal winningAmount;
}
