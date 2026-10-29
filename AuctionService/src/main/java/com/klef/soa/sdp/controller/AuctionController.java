package com.klef.soa.sdp.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.klef.soa.sdp.dto.AuctionDTO;
import com.klef.soa.sdp.dto.AuctionResponse;
import com.klef.soa.sdp.service.AuctionService;

import jakarta.validation.Valid;

@RestController
@Validated
@RequestMapping("/auction")
public class AuctionController {

    @Autowired
    private AuctionService service;

    @GetMapping("/")
    public String home() {
        return "Auction Service Project";
    }

    @PostMapping("/add")
    public ResponseEntity<AuctionResponse> saveAuction(@Valid @RequestBody AuctionDTO request) {
        return new ResponseEntity<>(service.createAuction(request), HttpStatus.CREATED);
    }

    @GetMapping("/displayall")
    public ResponseEntity<List<AuctionResponse>> getAllAuctions() {
        return ResponseEntity.ok(service.getAllAuctions());
    }

    @GetMapping("/display/{id}")
    public ResponseEntity<AuctionResponse> getAuctionById(@PathVariable Long id) {
        return ResponseEntity.ok(service.getAuctionById(id));
    }

    @PutMapping("/update/{id}")
    public ResponseEntity<AuctionResponse> updateAuction(
            @PathVariable Long id, @Valid @RequestBody AuctionDTO request) {
        return ResponseEntity.ok(service.updateAuction(id, request));
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<String> deleteAuction(@PathVariable Long id) {
        service.deleteAuction(id);
        return ResponseEntity.ok("Auction deleted successfully");
    }
}
