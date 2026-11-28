package com.klef.soa.sdp.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.klef.soa.sdp.entity.Payment;
import com.klef.soa.sdp.entity.PaymentStatus;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByGatewayTransactionId(String gatewayTransactionId);

    List<Payment> findByStatus(PaymentStatus status);

    boolean existsByAuctionIdAndStatusIn(Long auctionId, Collection<PaymentStatus> statuses);
}
