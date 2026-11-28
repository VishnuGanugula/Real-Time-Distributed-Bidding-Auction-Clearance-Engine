package com.klef.soa.sdp.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.klef.soa.sdp.dto.AuctionDTO;
import com.klef.soa.sdp.dto.AuctionResponse;
import com.klef.soa.sdp.service.AuctionService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@Validated
@RequiredArgsConstructor
@Tag(name = "Auctions", description = "Create and manage auctions")
@RequestMapping("/auctions")
public class AuctionController {

    private final AuctionService service;

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @Operation(summary = "Create auction", description = "Create an auction owned by the authenticated user.")
    @PostMapping
    public ResponseEntity<AuctionResponse> createAuction(
            Authentication authentication,
            @Valid @RequestBody AuctionDTO request) {
        return new ResponseEntity<>(
                service.createAuction(request, userId(authentication), userRole(authentication)),
                HttpStatus.CREATED);
    }

    @Operation(summary = "Display all auctions", description = "Return every auction.")
    @GetMapping
    public ResponseEntity<List<AuctionResponse>> getAllAuctions() {
        return ResponseEntity.ok(service.getAllAuctions());
    }

    @Operation(summary = "Display auction by ID", description = "Return one auction by its ID.")
    @GetMapping("/{id}")
    public ResponseEntity<AuctionResponse> getAuctionById(@PathVariable Long id) {
        return ResponseEntity.ok(service.getAuctionById(id));
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @Operation(summary = "Update auction", description = "Update an auction owned by the authenticated user or an admin.")
    @PutMapping("/{id}")
    public ResponseEntity<AuctionResponse> updateAuction(
            @PathVariable Long id,
            Authentication authentication,
            @Valid @RequestBody AuctionDTO request) {
        return ResponseEntity.ok(service.updateAuction(
                id, request, userId(authentication), userRole(authentication)));
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @Operation(summary = "Delete auction", description = "Delete an auction owned by the authenticated user or an admin.")
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteAuction(
            @PathVariable Long id,
            Authentication authentication) {
        service.deleteAuction(id, userId(authentication), userRole(authentication));
        return ResponseEntity.ok("Auction deleted successfully");
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @Operation(summary = "Cancel auction", description = "Cancel an auction owned by the authenticated user or an admin.")
    @PatchMapping("/{id}/cancel")
    public ResponseEntity<AuctionResponse> cancelAuction(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(service.cancelAuction(
                id, userId(authentication), userRole(authentication)));
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @Operation(summary = "Close auction", description = "Close an auction owned by the authenticated user or an admin.")
    @PatchMapping("/{id}/close")
    public ResponseEntity<AuctionResponse> closeAuction(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(service.closeAuction(
                id, userId(authentication), userRole(authentication)));
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'INTERNAL')")
    @Operation(summary = "Mark auction paid", description = "Mark a closed auction as paid after payment succeeds.")
    @PatchMapping("/{id}/mark-paid")
    public ResponseEntity<AuctionResponse> markAuctionPaid(@PathVariable Long id) {
        return ResponseEntity.ok(service.markAuctionPaid(id));
    }

    private Long userId(Authentication authentication) {
        return Long.valueOf(authentication.getName());
    }

    private String userRole(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith("ROLE_"))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Authenticated role is missing"))
                .substring("ROLE_".length());
    }
}
