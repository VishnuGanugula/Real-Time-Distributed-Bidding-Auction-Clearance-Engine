package com.klef.soa.sdp.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "payments_table")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; 
    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private Long auctionId;

    @Column(nullable = false)
    private BigDecimal amount; 

    @Column(nullable = false, length = 10)
    private String currency; 

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status; 
    
    @Column(unique = true)
    private String gatewayTransactionId; 
    
    private String paymentMethod; 

    @Column(updatable = false)
    private LocalDateTime createdAt;
    
    @Column
    private LocalDateTime updatedAt;
    
}