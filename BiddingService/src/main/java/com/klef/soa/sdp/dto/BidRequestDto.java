package com.klef.soa.sdp.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BidRequestDto {

    @Schema(description = "Authenticated bidder's AuthService account ID. USER callers may only submit their own token ID; ADMIN callers may place a bid for the supplied active user.",
            example = "7")
    private Long bidderId;

    @NotNull(message = "Auction ID is required")
    private Long auctionId;

    @NotNull(message = "Bid amount is required")
    @DecimalMin(value = "0.01", message = "Bid amount must be greater than zero")
    private BigDecimal amount;

    public BidRequestDto(Long auctionId, BigDecimal amount) {
        this.auctionId = auctionId;
        this.amount = amount;
    }
}
