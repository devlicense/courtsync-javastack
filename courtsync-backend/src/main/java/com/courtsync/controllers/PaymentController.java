package com.courtsync.controllers;

import com.courtsync.dto.ApiResponse;
import com.courtsync.models.Payment;
import com.courtsync.models.SplitPayment;
import com.courtsync.security.RoleGuard;
import com.courtsync.services.PaymentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final RoleGuard roleGuard;

    public PaymentController(PaymentService paymentService, RoleGuard roleGuard) {
        this.paymentService = paymentService;
        this.roleGuard = roleGuard;
    }

    @PostMapping("/create-order")
    public ResponseEntity<ApiResponse<Map<String, Object>>> createOrder(@RequestBody Map<String, String> body) {
        Map<String, Object> out = paymentService.createOrder(
            body.get("bookingId"), body.get("method"), roleGuard.currentUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(out));
    }

    @PostMapping("/verify")
    public ApiResponse<Map<String, Object>> verify(@RequestBody Map<String, String> body) {
        Payment payment = paymentService.verify(
            body.get("gateway_order_id"),
            body.get("gateway_payment_id"),
            body.get("gateway_signature"),
            roleGuard.currentUserId());
        return ApiResponse.ok(Map.of("payment", payment));
    }

    @PostMapping("/webhook")
    public ApiResponse<Object> webhook(@RequestBody Map<String, String> body) {
        paymentService.webhook(body.get("order_id"), body.get("payment_id"), body.get("status"));
        return ApiResponse.message("Webhook processed");
    }

    @PostMapping("/{id}/refund")
    public ApiResponse<Map<String, Object>> refund(@PathVariable String id, @RequestBody(required = false) Map<String, Object> body) {
        Double amount = body != null && body.get("amount") != null ? ((Number) body.get("amount")).doubleValue() : null;
        return ApiResponse.ok(Map.of("payment", paymentService.refund(id, amount)));
    }

    @PostMapping("/split")
    public ResponseEntity<ApiResponse<Map<String, Object>>> split(@RequestBody Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        List<Map<String, String>> participants = (List<Map<String, String>>) body.get("participants");
        SplitPayment sp = paymentService.initiateSplit(
            (String) body.get("bookingId"), participants, roleGuard.currentUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(Map.of("splitPayment", sp)));
    }

    @GetMapping("/split/{id}")
    public ApiResponse<Map<String, Object>> getSplit(@PathVariable String id) {
        return ApiResponse.ok(Map.of("splitPayment", paymentService.getSplit(id)));
    }
}
