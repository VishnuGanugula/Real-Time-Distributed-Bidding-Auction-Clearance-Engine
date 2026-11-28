package com.klef.soa.sdp.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import com.klef.soa.sdp.client.AuctionClient;
import com.klef.soa.sdp.client.BiddingClient;
import com.klef.soa.sdp.client.UserClient;
import com.klef.soa.sdp.dto.AuctionDTO;
import com.klef.soa.sdp.dto.BidDTO;
import com.klef.soa.sdp.dto.PaymentRequest;
import com.klef.soa.sdp.dto.PaymentResponse;
import com.klef.soa.sdp.dto.UserDTO;
import com.klef.soa.sdp.entity.Payment;
import com.klef.soa.sdp.entity.PaymentStatus;
import com.klef.soa.sdp.repository.PaymentRepository;
import com.klef.soa.sdp.service.PaymentServiceImpl;

@ExtendWith(MockitoExtension.class)
class PaymentServiceImplTest {

    @Mock
    private PaymentRepository repository;

    @Mock
    private UserClient userClient;

    @Mock
    private BiddingClient biddingClient;

    @Mock
    private AuctionClient auctionClient;

    @InjectMocks
    private PaymentServiceImpl paymentService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(paymentService, "internalServiceSecret", "internal-secret");
    }

    @Test
    void createPaymentUsesAuctionSnapshotWinnerWithoutCallingBiddingService() {
        PaymentRequest request = PaymentRequest.builder().auctionId(2L).build();
        when(repository.existsByAuctionIdAndStatusIn(eq(2L), anyList())).thenReturn(false);
        when(auctionClient.getAuctionById(2L))
                .thenReturn(AuctionDTO.builder()
                        .id(2L)
                        .status("CLOSED")
                        .winnerId(10L)
                        .winningAmount(new BigDecimal("100000.00"))
                        .build());
        when(userClient.getUserById(10L))
                .thenReturn(UserDTO.builder().fullName("Asha").status(true).build());
        when(repository.save(any(Payment.class))).thenAnswer(inv -> {
            Payment p = inv.getArgument(0);
            p.setId(55L);
            return p;
        });

        PaymentResponse response = paymentService.createPayment(request, 10L, false);

        assertEquals(55L, response.getPaymentId());
        assertEquals(10L, response.getUserId());
        assertEquals(new BigDecimal("100000.00"), response.getAmount());
        assertEquals("PENDING", response.getStatus());
        verify(biddingClient, never()).getHighestBid(any());
    }

    @Test
    void createPaymentFallsBackToBiddingServiceWhenSnapshotMissing() {
        PaymentRequest request = PaymentRequest.builder().auctionId(2L).build();
        when(repository.existsByAuctionIdAndStatusIn(eq(2L), anyList())).thenReturn(false);
        when(auctionClient.getAuctionById(2L))
                .thenReturn(AuctionDTO.builder().id(2L).status("CLOSED").build());
        when(biddingClient.getHighestBid(2L))
                .thenReturn(BidDTO.builder().auctionId(2L).bidderId(10L).amount(new BigDecimal("100000.00")).build());
        when(userClient.getUserById(10L))
                .thenReturn(UserDTO.builder().fullName("Asha").status(true).build());
        when(repository.save(any(Payment.class))).thenAnswer(inv -> {
            Payment p = inv.getArgument(0);
            p.setId(55L);
            return p;
        });

        PaymentResponse response = paymentService.createPayment(request, 10L, false);

        assertEquals(55L, response.getPaymentId());
        assertEquals(10L, response.getUserId());
        assertEquals(new BigDecimal("100000.00"), response.getAmount());
        assertEquals("PENDING", response.getStatus());
    }

    @Test
    void createPaymentRejectsActiveOrPaidAuction() {
        PaymentRequest request = PaymentRequest.builder().auctionId(2L).build();
        when(repository.existsByAuctionIdAndStatusIn(eq(2L), anyList())).thenReturn(false);
        when(auctionClient.getAuctionById(2L))
                .thenReturn(AuctionDTO.builder().id(2L).status("ACTIVE").build());

        assertThrows(IllegalStateException.class,
                () -> paymentService.createPayment(request, 10L, false));
        verify(repository, never()).save(any());
    }

    @Test
    void createPaymentRejectsNonWinner() {
        PaymentRequest request = PaymentRequest.builder().auctionId(2L).build();
        when(repository.existsByAuctionIdAndStatusIn(eq(2L), anyList())).thenReturn(false);
        when(auctionClient.getAuctionById(2L))
                .thenReturn(AuctionDTO.builder().id(2L).status("CLOSED").build());
        when(biddingClient.getHighestBid(2L))
                .thenReturn(BidDTO.builder().auctionId(2L).bidderId(10L).amount(new BigDecimal("500.00")).build());

        assertThrows(AccessDeniedException.class,
                () -> paymentService.createPayment(request, 99L, false));
        verify(repository, never()).save(any());
    }

    @Test
    void createPaymentRejectsDuplicateActivePayment() {
        PaymentRequest request = PaymentRequest.builder().auctionId(2L).build();
        when(repository.existsByAuctionIdAndStatusIn(eq(2L), anyList())).thenReturn(true);

        assertThrows(IllegalStateException.class,
                () -> paymentService.createPayment(request, 10L, false));
    }

    @Test
    void webhookCompletedVerifiesAmountAndMarksAuctionPaid() {
        Payment payment = Payment.builder()
                .id(1L)
                .userId(10L)
                .auctionId(2L)
                .amount(new BigDecimal("1000.00"))
                .currency("INR")
                .status(PaymentStatus.PENDING)
                .gatewayTransactionId("TXN-1")
                .build();
        when(repository.findByGatewayTransactionId("TXN-1")).thenReturn(Optional.of(payment));
        when(repository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));

        PaymentResponse response = paymentService.updatePaymentStatus(
                "TXN-1", PaymentStatus.COMPLETED, new BigDecimal("1000.00"));

        assertEquals("COMPLETED", response.getStatus());
        verify(auctionClient).markAuctionPaid(2L, "internal-secret");
    }

    @Test
    void webhookCompletedRejectsAmountMismatchWithoutMarkingAuctionPaid() {
        Payment payment = Payment.builder()
                .id(1L)
                .userId(10L)
                .auctionId(2L)
                .amount(new BigDecimal("1000.00"))
                .currency("INR")
                .status(PaymentStatus.PENDING)
                .gatewayTransactionId("TXN-1")
                .build();
        when(repository.findByGatewayTransactionId("TXN-1")).thenReturn(Optional.of(payment));

        assertThrows(IllegalArgumentException.class,
                () -> paymentService.updatePaymentStatus("TXN-1", PaymentStatus.COMPLETED, new BigDecimal("1.00")));

        verify(auctionClient, never()).markAuctionPaid(any(), any());
        verify(repository, never()).save(any());
    }

    @Test
    void getPaymentByIdAllowsOwnerAndAdminButForbidsOtherUsers() {
        Payment payment = Payment.builder()
                .id(1L)
                .userId(10L)
                .auctionId(2L)
                .amount(BigDecimal.valueOf(100))
                .currency("INR")
                .status(PaymentStatus.PENDING)
                .gatewayTransactionId("TXN-1")
                .build();
        when(repository.findById(1L)).thenReturn(Optional.of(payment));

        PaymentResponse ownerResult = paymentService.getPaymentById(1L, 10L, false);
        assertEquals(10L, ownerResult.getUserId());

        PaymentResponse adminResult = paymentService.getPaymentById(1L, 999L, true);
        assertEquals(1L, adminResult.getPaymentId());

        assertThrows(AccessDeniedException.class,
                () -> paymentService.getPaymentById(1L, 99L, false));
    }
}
