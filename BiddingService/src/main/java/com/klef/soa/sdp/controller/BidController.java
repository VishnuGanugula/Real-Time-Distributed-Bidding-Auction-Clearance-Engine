package com.klef.soa.sdp.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.klef.soa.sdp.dto.BidRequestDto;
import com.klef.soa.sdp.dto.BidResponseDto;
import com.klef.soa.sdp.service.BidService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@Validated
@RequiredArgsConstructor
@RequestMapping("/bids")
public class BidController {

    private final BidService service;

    @Value("${server.port}")
    private String port;

    @GetMapping("/instance")
    public String instance() {
        return "Bid Service instance running on port: " + port;
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @PostMapping
    public ResponseEntity<BidResponseDto> placeBid(
            @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody BidRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.placeBid(userId, request));
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @GetMapping("/auction/{auctionId}")
    public ResponseEntity<List<BidResponseDto>> getBidsByAuction(@PathVariable Long auctionId) {
        return ResponseEntity.ok(service.getBidsByAuctionId(auctionId));
    }

    @PreAuthorize("hasRole('ADMIN') or #userId.toString() == authentication.name")
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<BidResponseDto>> getBidsByUser(@PathVariable Long userId) {
        return ResponseEntity.ok(service.getBidsByBidderId(userId));
    }

    @GetMapping("/{auctionId}/highest")
    public ResponseEntity<BidResponseDto> getHighestBid(@PathVariable Long auctionId) {
        return ResponseEntity.ok(service.getHighestBid(auctionId));
    }
}
