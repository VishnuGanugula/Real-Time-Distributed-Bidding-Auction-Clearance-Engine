package com.klef.soa.sdp.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.klef.soa.sdp.dto.BidRequestDto;
import com.klef.soa.sdp.dto.BidResponseDto;
import com.klef.soa.sdp.service.BidService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@Validated
@RequiredArgsConstructor
@Tag(name = "Bids", description = "Place bids and inspect auction bidding activity")
@RequestMapping("/bids")
public class BidController {

    private final BidService service;

    @Value("${server.port}")
    private String port;

    @Operation(summary = "Display bidding service instance", description = "Return the port serving this instance.")
    @GetMapping("/instance")
    public String instance() {
        return "Bid Service instance running on port: " + port;
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @Operation(summary = "Place bid", description = "USER callers may bid only as their token account ID. ADMIN callers may provide bidderId to place a bid for an active user.")
    @PostMapping
    public ResponseEntity<BidResponseDto> placeBid(
            Authentication authentication,
            @Valid @RequestBody BidRequestDto request) {
        Long bidderId = resolveBidderId(authentication, request.getBidderId());
        return ResponseEntity.status(HttpStatus.CREATED).body(service.placeBid(bidderId, request));
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @Operation(summary = "Display bids for auction", description = "Return bids for an auction, ordered by amount.")
    @GetMapping("/auction/{auctionId}")
    public ResponseEntity<List<BidResponseDto>> getBidsByAuction(@PathVariable Long auctionId) {
        return ResponseEntity.ok(service.getBidsByAuctionId(auctionId));
    }

    @PreAuthorize("hasRole('ADMIN') or #userId.toString() == authentication.name")
    @Operation(summary = "Display bids for user", description = "Return bids placed by one user; users may view their own.")
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<BidResponseDto>> getBidsByUser(@PathVariable Long userId) {
        return ResponseEntity.ok(service.getBidsByBidderId(userId));
    }

    @Operation(summary = "Display highest bid", description = "Return the current highest bid for an auction.")
    @GetMapping("/{auctionId}/highest")
    public ResponseEntity<BidResponseDto> getHighestBid(@PathVariable Long auctionId) {
        return ResponseEntity.ok(service.getHighestBid(auctionId));
    }

    private Long resolveBidderId(Authentication authentication, Long requestedBidderId) {
        Long authenticatedUserId = Long.valueOf(authentication.getName());
        boolean isAdmin = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_ADMIN"::equals);

        if (isAdmin) {
            return requestedBidderId != null ? requestedBidderId : authenticatedUserId;
        }
        if (requestedBidderId != null && !requestedBidderId.equals(authenticatedUserId)) {
            throw new AccessDeniedException("A USER can place a bid only with their own bidderId");
        }
        return authenticatedUserId;
    }
}
