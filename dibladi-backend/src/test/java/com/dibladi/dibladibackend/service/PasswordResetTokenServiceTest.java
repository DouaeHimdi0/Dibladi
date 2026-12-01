package com.dibladi.dibladibackend.service;

import com.dibladi.dibladibackend.entity.PasswordResetToken;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class PasswordResetTokenServiceTest {

    private final PasswordResetTokenService tokenService = new PasswordResetTokenService();

    @Test
    void generatesUniqueUrlSafeTokensWithThirtyTwoRandomBytes() {
        String first = tokenService.generateToken();
        String second = tokenService.generateToken();

        assertEquals(43, first.length());
        assertTrue(first.matches("[A-Za-z0-9_-]+"));
        assertEquals(32, Base64.getUrlDecoder().decode(first).length);
        assertNotEquals(first, second);
    }

    @Test
    void hashesTokensAndValidatesOnlyUnusedUnexpiredTokens() {
        String rawToken = tokenService.generateToken();
        String hash = tokenService.hashToken(rawToken);
        LocalDateTime now = LocalDateTime.now();
        PasswordResetToken token = PasswordResetToken.builder()
                .tokenHash(hash)
                .expiresAt(now.plusMinutes(30))
                .build();

        assertEquals(64, hash.length());
        assertNotEquals(rawToken, hash);
        assertTrue(tokenService.isValid(token, now));

        token.setExpiresAt(now);
        assertFalse(tokenService.isValid(token, now));

        token.setExpiresAt(now.plusMinutes(30));
        token.setUsedAt(now);
        assertFalse(tokenService.isValid(token, now));
        assertFalse(tokenService.isValid(null, now));
    }
}
