package com.courtsync.utils;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

/**
 * HMAC-SHA256 helper for mock payment gateway signature verification.
 * Uses constant-time comparison to avoid timing attacks.
 */
@Component
public class HmacUtil {

    private final String secret;

    public HmacUtil(@Value("${app.payment.secret}") String secret) {
        this.secret = secret;
    }

    public String generateSignature(String orderId, String paymentId) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] raw = mac.doFinal((orderId + "|" + paymentId).getBytes(StandardCharsets.UTF_8));
            return hex(raw);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate HMAC", e);
        }
    }

    public boolean verifySignature(String orderId, String paymentId, String signature) {
        String expected = generateSignature(orderId, paymentId);
        return constantTimeEquals(expected, signature);
    }

    private static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null || a.length() != b.length()) return false;
        int result = 0;
        for (int i = 0; i < a.length(); i++) {
            result |= a.charAt(i) ^ b.charAt(i);
        }
        return result == 0;
    }

    private static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
