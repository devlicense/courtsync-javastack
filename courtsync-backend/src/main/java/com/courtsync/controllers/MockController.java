package com.courtsync.controllers;

import com.courtsync.dto.ApiResponse;
import com.courtsync.models.MockEmail;
import com.courtsync.repositories.MockEmailRepository;
import com.courtsync.utils.HmacUtil;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;

import java.security.SecureRandom;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/mock")
public class MockController {

    private final MockEmailRepository mockEmailRepository;
    private final HmacUtil hmacUtil;
    private final SecureRandom secureRandom;

    public MockController(MockEmailRepository mockEmailRepository,
                          HmacUtil hmacUtil,
                          SecureRandom secureRandom) {
        this.mockEmailRepository = mockEmailRepository;
        this.hmacUtil = hmacUtil;
        this.secureRandom = secureRandom;
    }

    @GetMapping("/payment")
    public ApiResponse<Map<String, Object>> payment(@RequestParam(required = false) String orderId,
                                                    @RequestParam(required = false) Double amount,
                                                    @RequestParam(defaultValue = "INR") String currency) {
        Map<String, Object> testCards = Map.of(
            "success", "4111111111111111",
            "failure", "4000000000000002"
        );
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("orderId", orderId);
        out.put("amount", amount);
        out.put("currency", currency);
        out.put("methods", List.of("card", "upi", "wallet", "net_banking"));
        out.put("testCards", testCards);
        return ApiResponse.ok(out);
    }

    @PostMapping("/payment/process")
    public ApiResponse<Map<String, Object>> process(@RequestBody Map<String, String> body) {
        String orderId = body.get("orderId");
        String method = body.get("method");
        String cardNumber = body.get("cardNumber");

        boolean isSuccess = !"4000000000000002".equals(cardNumber);
        String paymentId = "pay_" + randomHex(16);
        String signature = isSuccess ? hmacUtil.generateSignature(orderId, paymentId) : "";

        try { Thread.sleep(200); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("orderId", orderId);
        data.put("paymentId", paymentId);
        data.put("status", isSuccess ? "success" : "failed");
        data.put("signature", signature);
        data.put("method", method);
        return ApiResponse.ok(data);
    }

    @GetMapping("/emails")
    public ApiResponse<Map<String, Object>> emails(@RequestParam(required = false) String to,
                                                   @RequestParam(required = false) String type,
                                                   @RequestParam(defaultValue = "1") int page,
                                                   @RequestParam(defaultValue = "20") int limit) {
        PageRequest pr = PageRequest.of(Math.max(0, page - 1), limit, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<MockEmail> result;
        if (to != null && !to.isBlank()) result = mockEmailRepository.findByTo(to, pr);
        else if (type != null && !type.isBlank()) result = mockEmailRepository.findByType(type, pr);
        else result = mockEmailRepository.findAll(pr);

        return ApiResponse.ok(Map.of(
            "emails", result.getContent(),
            "pagination", Map.of("page", page, "limit", limit, "total", result.getTotalElements())
        ));
    }

    private String randomHex(int bytes) {
        byte[] b = new byte[bytes];
        secureRandom.nextBytes(b);
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }
}
