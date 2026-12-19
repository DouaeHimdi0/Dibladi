package com.dibladi.dibladibackend.service;

import com.dibladi.dibladibackend.entity.PasswordResetRateLimit;
import com.dibladi.dibladibackend.entity.PasswordResetToken;
import com.dibladi.dibladibackend.entity.User;
import com.dibladi.dibladibackend.enums.AccountStatus;
import com.dibladi.dibladibackend.repository.PasswordResetRateLimitRepository;
import com.dibladi.dibladibackend.repository.PasswordResetTokenRepository;
import com.dibladi.dibladibackend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PasswordResetService {

    public static final String GENERIC_MESSAGE =
            "Si un compte actif avec cette adresse existe, un e-mail de réinitialisation lui sera envoyé.";

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordResetRateLimitRepository rateLimitRepository;
    private final PasswordResetTokenService tokenService;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    @Value("${app.password-reset.token-validity-minutes}")
    private long tokenValidityMinutes;

    @Transactional
    public void requestReset(String email, String ipAddress) {
        String normalizedEmail = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        LocalDateTime now = LocalDateTime.now();
        boolean withinLimit = incrementAndCheck("email:" + normalizedEmail, now)
                & incrementAndCheck("ip:" + (ipAddress == null ? "" : ipAddress), now);

        if (!withinLimit || normalizedEmail.isBlank()) {
            if (!withinLimit) {
                log.info("Password reset rate limit reached for an anonymized email/IP scope");
            }
            return;
        }

        Optional<User> maybeUser = userRepository.findByEmailIgnoreCaseForUpdate(normalizedEmail);
        if (maybeUser.isEmpty()) {
            return;
        }

        User user = maybeUser.get();
        if (user.getStatus() != AccountStatus.ACTIVE) {
            return;
        }
        if (user.getPassword() == null || user.getPassword().isBlank()) {
            emailService.sendGoogleSignInReminder(user.getEmail());
            return;
        }

        tokenRepository.deleteAllByUserId(user.getId());
        String rawToken = tokenService.generateToken();
        PasswordResetToken token = PasswordResetToken.builder()
                .user(user)
                .tokenHash(tokenService.hashToken(rawToken))
                .expiresAt(now.plusMinutes(tokenValidityMinutes))
                .build();
        tokenRepository.save(token);
        emailService.sendPasswordResetEmail(user.getEmail(), rawToken);
    }

    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new IllegalArgumentException("Le lien de réinitialisation est invalide ou expiré.");
        }
        LocalDateTime now = LocalDateTime.now();
        PasswordResetToken token = tokenRepository
                .findByTokenHashAndUsedAtIsNullAndExpiresAtAfter(tokenService.hashToken(rawToken), now)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Le lien de réinitialisation est invalide ou expiré."));
        if (!tokenService.isValid(token, now) || token.getUser().getStatus() != AccountStatus.ACTIVE) {
            throw new IllegalArgumentException("Le lien de réinitialisation est invalide ou expiré.");
        }

        validatePassword(newPassword);
        if (tokenRepository.markUsedIfStillValid(token.getId(), now) != 1) {
            throw new IllegalArgumentException("Le lien de réinitialisation est invalide ou expiré.");
        }
        String encodedPassword = passwordEncoder.encode(newPassword);
        if (userRepository.updatePasswordIfStatusMatches(
                token.getUser().getId(), AccountStatus.ACTIVE, encodedPassword) != 1) {
            throw new IllegalArgumentException("Le lien de réinitialisation est invalide ou expiré.");
        }
    }

    private boolean incrementAndCheck(String scope, LocalDateTime now) {
        String scopeHash = sha256(scope);
        LocalDateTime cutoff = now.minusHours(1);
        rateLimitRepository.increment(scopeHash, now, cutoff);
        PasswordResetRateLimit rateLimit = rateLimitRepository.findById(scopeHash)
                .orElseThrow(() -> new IllegalStateException("Password reset rate limit entry was not persisted"));
        return rateLimit.getRequestCount() <= 3;
    }

    private String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }

    private void validatePassword(String password) {
        if (password == null || password.length() < 8
                || !password.matches("(?s)(?=.*\\p{L})(?=.*\\d).+")) {
            throw new IllegalArgumentException(
                    "Le mot de passe doit contenir au moins 8 caractères, avec des lettres et des chiffres.");
        }
    }
}
