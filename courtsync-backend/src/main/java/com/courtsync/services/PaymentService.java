package com.courtsync.services;

import com.courtsync.exceptions.AppException;
import com.courtsync.exceptions.NotFoundException;
import com.courtsync.models.Booking;
import com.courtsync.models.Notification;
import com.courtsync.models.Payment;
import com.courtsync.models.SplitPayment;
import com.courtsync.models.User;
import com.courtsync.repositories.*;
import com.courtsync.utils.HmacUtil;
import com.courtsync.utils.MockEmailSender;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;
    private final SplitPaymentRepository splitPaymentRepository;
    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final MockEmailSender emailSender;
    private final HmacUtil hmacUtil;         // BUG: BE-11 — bean is injected but never used
    private final SecureRandom secureRandom;

    public PaymentService(PaymentRepository paymentRepository,
                          BookingRepository bookingRepository,
                          SplitPaymentRepository splitPaymentRepository,
                          NotificationRepository notificationRepository,
                          UserRepository userRepository,
                          MockEmailSender emailSender,
                          HmacUtil hmacUtil,
                          SecureRandom secureRandom) {
        this.paymentRepository = paymentRepository;
        this.bookingRepository = bookingRepository;
        this.splitPaymentRepository = splitPaymentRepository;
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.emailSender = emailSender;
        this.hmacUtil = hmacUtil;
        this.secureRandom = secureRandom;
    }

    public Map<String, Object> createOrder(String bookingId, String method, String userId) {
        Booking booking = bookingRepository.findById(bookingId)
            .orElseThrow(() -> new NotFoundException("Booking not found"));

        String orderId = "order_" + randomHex(16);
        Payment payment = Payment.builder()
            .booking(booking.getId())
            .user(userId)
            .amount(booking.getTotalAmount())
            .method(method != null ? method : "card")
            .gatewayOrderId(orderId)
            .status("pending")
            .build();
        payment = paymentRepository.save(payment);

        return Map.of(
            "orderId", orderId,
            "amount", booking.getTotalAmount(),
            "currency", "INR",
            "paymentId", payment.getId()
        );
    }

    /**
     * BUG: BE-11 — the HmacUtil bean is imported/injected above but
     * verifySignature() is never called here. We trust whatever signature
     * the client sent and mark the payment completed, which means anyone
     * who knows the order id can fake a payment.
     */
    public Payment verify(String gatewayOrderId, String gatewayPaymentId, String gatewaySignature, String userId) {
        Payment payment = paymentRepository.findByGatewayOrderId(gatewayOrderId)
            .orElseThrow(() -> new NotFoundException("Payment not found"));

        payment.setStatus("completed");
        payment.setGatewayPaymentId(gatewayPaymentId);
        payment.setGatewaySignature(gatewaySignature);
        paymentRepository.save(payment);

        bookingRepository.findById(payment.getBooking()).ifPresent(b -> {
            b.setStatus("confirmed");
            b.setPaymentStatus("paid");
            bookingRepository.save(b);
        });

        notificationRepository.save(Notification.builder()
            .user(userId)
            .type("payment_success")
            .title("Payment Successful")
            .message("Payment of INR " + payment.getAmount() + " completed successfully.")
            .metadata(Map.of("paymentId", payment.getId()))
            .build());

        User user = userRepository.findById(userId).orElse(null);
        if (user != null) {
            emailSender.send(user.getEmail(),
                "Payment Confirmation - CourtSync",
                "Your payment of INR " + payment.getAmount() + " has been confirmed.",
                "payment_receipt",
                Map.of("paymentId", payment.getId()));
        }
        return payment;
    }

    public Map<String, Object> webhook(String orderId, String paymentId, String status) {
        Payment payment = paymentRepository.findByGatewayOrderId(orderId)
            .orElseThrow(() -> new NotFoundException("Payment not found"));

        payment.setStatus("success".equalsIgnoreCase(status) ? "completed" : "failed");
        payment.setGatewayPaymentId(paymentId);
        paymentRepository.save(payment);

        if ("success".equalsIgnoreCase(status)) {
            bookingRepository.findById(payment.getBooking()).ifPresent(b -> {
                b.setStatus("confirmed");
                b.setPaymentStatus("paid");
                bookingRepository.save(b);
            });
        }
        return Map.of("message", "Webhook processed");
    }

    public Payment refund(String paymentId, Double amount) {
        Payment payment = paymentRepository.findById(paymentId)
            .orElseThrow(() -> new NotFoundException("Payment not found"));
        double refundAmount = amount != null ? amount : payment.getAmount();
        payment.setStatus("refunded");
        payment.setRefundAmount(refundAmount);
        payment.setRefundId("refund_" + randomHex(8));
        return paymentRepository.save(payment);
    }

    public SplitPayment initiateSplit(String bookingId,
                                      List<Map<String, String>> participants,
                                      String userId) {
        if (participants == null || participants.size() < 1 || participants.size() > 3) {
            throw new AppException("Split requires 2-4 players total (1-3 friends)", HttpStatus.BAD_REQUEST);
        }
        Booking booking = bookingRepository.findById(bookingId)
            .orElseThrow(() -> new NotFoundException("Booking not found"));

        int splitCount = participants.size() + 1;
        double perPerson = Math.ceil(booking.getTotalAmount() / splitCount);

        List<SplitPayment.Participant> pList = new ArrayList<>();
        for (Map<String, String> p : participants) {
            pList.add(SplitPayment.Participant.builder()
                .email(p.get("email"))
                .user(p.get("userId"))
                .status("pending")
                .build());
        }

        SplitPayment sp = SplitPayment.builder()
            .booking(booking.getId())
            .initiator(userId)
            .totalAmount(booking.getTotalAmount())
            .splitCount(splitCount)
            .perPersonAmount(perPerson)
            .participants(pList)
            .status("pending")
            .expiresAt(Instant.now().plus(30, ChronoUnit.MINUTES))
            .build();
        sp = splitPaymentRepository.save(sp);

        for (Map<String, String> p : participants) {
            emailSender.send(p.get("email"),
                "Split Payment Invite - CourtSync",
                "You've been invited to split a booking. Your share: INR " + perPerson + ". Pay within 30 minutes.",
                "split_payment_invite",
                Map.of("splitPaymentId", sp.getId()));
        }
        return sp;
    }

    public SplitPayment getSplit(String splitId) {
        return splitPaymentRepository.findById(splitId)
            .orElseThrow(() -> new NotFoundException("Split payment not found"));
    }

    private String randomHex(int bytes) {
        byte[] b = new byte[bytes];
        secureRandom.nextBytes(b);
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }
}
