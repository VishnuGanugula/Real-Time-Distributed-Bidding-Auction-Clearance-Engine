package com.klef.soa.sdp.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.klef.soa.sdp.entity.PaymentStatus;
import com.klef.soa.sdp.entity.Payments;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payments, Long> 
{

    Optional<Payments> findByGatewayTransactionId(String gatewayTransactionId);

    List<Payments> findByStatus(PaymentStatus status);
}