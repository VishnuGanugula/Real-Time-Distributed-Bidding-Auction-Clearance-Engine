package com.klef.soa.sdp.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BidResponseDto {

    private Long bidId;

    private Long auctionId;

    private Long bidderId;

    private BigDecimal amount;

    private String status;

    private LocalDateTime timestamp;
}
