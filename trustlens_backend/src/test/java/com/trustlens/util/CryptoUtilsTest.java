package com.trustlens.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class CryptoUtilsTest {

    @Test
    @DisplayName("Should generate valid SHA-256 hex string")
    void shouldGenerateValidSha256Hex() {
        String input = "TrustLens Provenance Verification";
        String hash = CryptoUtils.sha256Hex(input);

        assertNotNull(hash);
        assertEquals(64, hash.length());
        assertTrue(hash.matches("^[a-f0-9]{64}$"));

        // Verify deterministic output
        assertEquals(hash, CryptoUtils.sha256Hex(input));
    }

    @Test
    @DisplayName("Should generate cryptographically random token of specified byte length")
    void shouldGenerateRandomTokens() {
        String token1 = CryptoUtils.generateRandomToken(32);
        String token2 = CryptoUtils.generateRandomToken(32);

        assertNotNull(token1);
        assertNotNull(token2);
        assertNotEquals(token1, token2);
        assertTrue(token1.length() >= 32);
    }
}
