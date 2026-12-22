package com.civicportal.grievance.identity.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TokenCodecTest {

    @Test
    void opaqueTokensAreLongUrlSafeAndUnique() {
        String a = TokenCodec.newOpaqueToken();
        String b = TokenCodec.newOpaqueToken();
        assertEquals(43, a.length());
        assertTrue(a.matches("[A-Za-z0-9_-]{43}"));
        assertNotEquals(a, b);
    }

    @Test
    void hashIsStable64CharLowercaseHex() {
        String hash = TokenCodec.sha256Hex("example");
        assertEquals("50d858e0985ecc7f60418aaf0cc5ab587f42c2570a884095a9e8ccacd0f6545c", hash);
        assertTrue(hash.matches("[0-9a-f]{64}"));
    }
}
