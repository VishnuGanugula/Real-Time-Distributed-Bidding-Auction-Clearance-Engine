package com.klef.soa.sdp.controller;

import com.klef.soa.sdp.dto.BidDTO;
import com.klef.soa.sdp.entity.Bid;
import com.klef.soa.sdp.service.BidService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/bids")
public class BidController {

    private final BidService service;

    @Value("${server.port}")
    private String port;

    public BidController(BidService service) {
        this.service = service;
    }

    @GetMapping("/")
    public String home() {
        return "Bid Service Project";
    }

    @GetMapping("/instance")
    public String instance() {
        return "Bid Service instance running on port: " + port;
    }

    @PostMapping("/add")
    public ResponseEntity<Bid> createBid(@RequestBody BidDTO bidDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createBid(bidDTO));
    }

    @GetMapping("/displayall")
    public ResponseEntity<List<Bid>> getAllBids() {
        return ResponseEntity.ok(service.getAllBids());
    }

    @GetMapping("/display/{id}")
    public ResponseEntity<Bid> getBidById(@PathVariable Long id) {
        return ResponseEntity.ok(service.getBidById(id));
    }

    @PutMapping("/update/{id}")
    public ResponseEntity<Bid> updateBid(@PathVariable Long id, @RequestBody BidDTO bidDTO) {
        return ResponseEntity.ok(service.updateBid(id, bidDTO));
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<String> deleteBid(@PathVariable Long id) {
        service.deleteBid(id);
        return ResponseEntity.ok("Bid deleted successfully.");
    }
}
