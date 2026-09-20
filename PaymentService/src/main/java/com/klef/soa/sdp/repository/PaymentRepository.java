package com.klef.soa.sdp.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.klef.soa.sdp.entity.PaymentStatus;
import com.klef.soa.sdp.entity.Payment;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> 
{

    Optional<Payment> findByGatewayTransactionId(String gatewayTransactionId);

    List<Payment> findByStatus(PaymentStatus status);
}