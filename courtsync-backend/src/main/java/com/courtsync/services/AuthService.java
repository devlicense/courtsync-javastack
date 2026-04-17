package com.courtsync.services;

import com.courtsync.dto.auth.*;
import com.courtsync.exceptions.AppException;
import com.courtsync.models.User;
import com.courtsync.repositories.UserRepository;
import com.courtsync.security.JwtService;
import com.courtsync.utils.MockEmailSender;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final MockEmailSender emailSender;
    private final SecureRandom secureRandom;

    // NOTE: PasswordEncoder is deliberately not injected here — see BE-01.
    public AuthService(UserRepository userRepository,
                       JwtService jwtService,
                       MockEmailSender emailSender,
                       SecureRandom secureRandom) {
        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.emailSender = emailSender;
        this.secureRandom = secureRandom;
    }

    public Map<String, Object> register(RegisterRequest req) {
        // BUG: BE-01 — we store the raw password. PasswordEncoder is a bean
        // in SecurityConfig but is never injected or called. Combined with the
        // missing unique email index, this makes auth completely insecure.
        User user = User.builder()
            .name(req.getName())
            .email(req.getEmail().toLowerCase())
            .password(req.getPassword())      // <-- raw, unhashed
            .role(req.getRole() != null ? req.getRole() : "player")
            .build();
        user = userRepository.save(user);

        String token = jwtService.generate(user.getId(), user.getRole());

        emailSender.send(
            user.getEmail(),
            "Welcome to CourtSync!",
            "Hi " + user.getName() + ", welcome to CourtSync! Start booking courts today.",
            "welcome"
        );

        Map<String, Object> out = new HashMap<>();
        out.put("user", publicUser(user));
        out.put("token", token);
        return out;
    }

    public Map<String, Object> login(LoginRequest req) {
        Optional<User> maybe = userRepository.findByEmail(req.getEmail().toLowerCase());
        if (maybe.isEmpty()) {
            throw new AppException("Invalid credentials", HttpStatus.UNAUTHORIZED);
        }
        User user = maybe.get();

        // BUG: BE-01 — plaintext comparison. Should be passwordEncoder.matches(raw, hash).
        if (!user.getPassword().equals(req.getPassword())) {
            throw new AppException("Invalid credentials", HttpStatus.UNAUTHORIZED);
        }

        String token = jwtService.generate(user.getId(), user.getRole());

        Map<String, Object> out = new HashMap<>();
        out.put("user", publicUser(user));
        out.put("accessToken", token);
        return out;
    }

    public Map<String, Object> refresh(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new AppException("No refresh token", HttpStatus.UNAUTHORIZED);
        }
        User user = userRepository.findByRefreshToken(refreshToken)
            .orElseThrow(() -> new AppException("Invalid refresh token", HttpStatus.UNAUTHORIZED));

        // BUG: BE-03 — just reissues the same long-lived access token. No rotation.
        String accessToken = jwtService.generate(user.getId(), user.getRole());
        return Map.of("accessToken", accessToken);
    }

    public void forgotPassword(String email) {
        Optional<User> maybe = userRepository.findByEmail(email.toLowerCase());
        if (maybe.isEmpty()) return; // don't leak whether the email exists

        User user = maybe.get();
        byte[] rnd = new byte[32];
        secureRandom.nextBytes(rnd);
        String rawToken = bytesToHex(rnd);
        user.setResetPasswordToken(sha256(rawToken));
        user.setResetPasswordExpiry(Instant.now().plus(30, ChronoUnit.MINUTES));
        userRepository.save(user);

        emailSender.send(
            email,
            "Password Reset - CourtSync",
            "Use this token to reset your password (valid for 30 minutes): " + rawToken,
            "password_reset",
            Map.of("resetToken", rawToken)
        );
    }

    public void resetPassword(String rawToken, String newPassword) {
        String hashed = sha256(rawToken);
        User user = userRepository.findByResetPasswordToken(hashed)
            .orElseThrow(() -> new AppException("Invalid or expired reset token", HttpStatus.BAD_REQUEST));
        if (user.getResetPasswordExpiry() == null ||
            user.getResetPasswordExpiry().isBefore(Instant.now())) {
            throw new AppException("Invalid or expired reset token", HttpStatus.BAD_REQUEST);
        }

        // BUG: BE-01 — still storing the raw password on reset.
        user.setPassword(newPassword);
        user.setResetPasswordToken(null);
        user.setResetPasswordExpiry(null);
        userRepository.save(user);
    }

    public User updateProfile(String userId, UpdateProfileRequest req) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new AppException("User not found", HttpStatus.NOT_FOUND));
        if (req.getName() != null) user.setName(req.getName());
        if (req.getPhone() != null) user.setPhone(req.getPhone());
        if (req.getAvatar() != null) user.setAvatar(req.getAvatar());
        return userRepository.save(user);
    }

    // ---- helpers ----

    private Map<String, Object> publicUser(User u) {
        Map<String, Object> m = new HashMap<>();
        m.put("_id", u.getId());
        m.put("name", u.getName());
        m.put("email", u.getEmail());
        m.put("role", u.getRole());
        m.put("avatar", u.getAvatar());
        m.put("phone", u.getPhone());
        return m;
    }

    private static String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return bytesToHex(md.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) sb.append(String.format("%02x", b));
        return sb.toString();
    }
}
