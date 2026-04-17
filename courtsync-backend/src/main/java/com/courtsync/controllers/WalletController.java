package com.courtsync.controllers;

import com.courtsync.dto.ApiResponse;
import com.courtsync.exceptions.AppException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * BUG: BE-20 — wallet is completely hollow. We return a hardcoded zero
 * balance and an empty transactions list. There is no wallet document on
 * the User, no transaction collection, and top-up returns the requested
 * amount as the "new balance" without actually persisting anything.
 * The frontend already renders a wallet page that relies on this endpoint.
 */
@RestController
@RequestMapping("/api/wallet")
public class WalletController {

    @GetMapping
    public ApiResponse<Map<String, Object>> balance() {
        return ApiResponse.ok(Map.of(
            "balance", 0,
            "transactions", List.of()
        ));
    }

    @PostMapping("/topup")
    public ApiResponse<Map<String, Object>> topup(@RequestBody Map<String, Object> body) {
        Object amountObj = body.get("amount");
        if (amountObj == null) throw new AppException("Invalid amount", HttpStatus.BAD_REQUEST);
        double amount = ((Number) amountObj).doubleValue();
        if (amount <= 0) throw new AppException("Invalid amount", HttpStatus.BAD_REQUEST);

        return ApiResponse.ok(Map.of(
            "balance", amount,
            "transaction", Map.of(
                "type", "credit",
                "amount", amount,
                "description", "Wallet top-up",
                "createdAt", Instant.now()
            )
        ));
    }
}
