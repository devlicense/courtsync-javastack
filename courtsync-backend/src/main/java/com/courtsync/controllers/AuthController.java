package com.courtsync.controllers;

import com.courtsync.dto.ApiResponse;
import com.courtsync.dto.auth.*;
import com.courtsync.security.RoleGuard;
import com.courtsync.services.AuthService;
import com.courtsync.models.User;
import com.courtsync.repositories.UserRepository;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final UserRepository userRepository;
    private final RoleGuard roleGuard;

    public AuthController(AuthService authService, UserRepository userRepository, RoleGuard roleGuard) {
        this.authService = authService;
        this.userRepository = userRepository;
        this.roleGuard = roleGuard;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<Map<String, Object>>> register(@Valid @RequestBody RegisterRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(authService.register(req)));
    }

    @PostMapping("/login")
    public ApiResponse<Map<String, Object>> login(@Valid @RequestBody LoginRequest req) {
        return ApiResponse.ok(authService.login(req));
    }

    @PostMapping("/refresh")
    public ApiResponse<Map<String, Object>> refresh(HttpServletRequest req) {
        String refreshToken = null;
        if (req.getCookies() != null) {
            for (Cookie c : req.getCookies()) {
                if ("refreshToken".equals(c.getName())) refreshToken = c.getValue();
            }
        }
        return ApiResponse.ok(authService.refresh(refreshToken));
    }

    @PostMapping("/forgot-password")
    public ApiResponse<Object> forgotPassword(@Valid @RequestBody ForgotPasswordRequest req) {
        authService.forgotPassword(req.getEmail());
        return ApiResponse.message("If email exists, reset link sent");
    }

    @PostMapping("/reset-password/{token}")
    public ApiResponse<Object> resetPassword(@PathVariable String token,
                                             @Valid @RequestBody ResetPasswordRequest req) {
        authService.resetPassword(token, req.getPassword());
        return ApiResponse.message("Password reset successful");
    }

    @GetMapping("/me")
    public ApiResponse<Map<String, Object>> me() {
        Optional<User> user = userRepository.findById(roleGuard.currentUserId());
        return ApiResponse.ok(Map.of("user", user.orElse(null)));
    }

    @PutMapping("/profile")
    public ApiResponse<Map<String, Object>> updateProfile(@RequestBody UpdateProfileRequest req) {
        User updated = authService.updateProfile(roleGuard.currentUserId(), req);
        return ApiResponse.ok(Map.of("user", updated));
    }

    @PostMapping("/logout")
    public ApiResponse<Object> logout(HttpServletResponse res) {
        Cookie c = new Cookie("refreshToken", "");
        c.setMaxAge(0);
        c.setPath("/");
        res.addCookie(c);
        return ApiResponse.message("Logged out");
    }
}
