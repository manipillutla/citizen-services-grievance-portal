package com.civicportal.grievance.complaint.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;

class ReferenceNumberGeneratorTest {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    private ReferenceNumberGenerator generatorAt(String instant) {
        return new ReferenceNumberGenerator(new Random(42), Clock.fixed(Instant.parse(instant), ZoneId.of("UTC")), IST);
    }

    @Test
    void matchesPublicFormat() {
        String ref = generatorAt("2026-12-18T10:00:00Z").next();
        assertTrue(ReferenceNumberGenerator.isValidFormat(ref), ref);
        assertTrue(ref.startsWith("CSP-2026-"));
        assertEquals(17, ref.length());
    }

    @Test
    void usesPortalTimeZoneForTheYear() {
        // 2026-12-31 20:00 UTC is already 2027-01-01 01:30 in Asia/Kolkata
        String ref = generatorAt("2026-12-31T20:00:00Z").next();
        assertTrue(ref.startsWith("CSP-2027-"), ref);
    }

    @Test
    void neverUsesAmbiguousCharacters() {
        ReferenceNumberGenerator generator = generatorAt("2026-12-18T10:00:00Z");
        for (int i = 0; i < 2000; i++) {
            String random = generator.next().substring(9);
            assertFalse(random.matches(".*[01ILO].*"), random);
        }
    }

    @Test
    void isNotSequentialAndRarelyCollides() {
        ReferenceNumberGenerator generator = new ReferenceNumberGenerator();
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 20000; i++) {
            assertTrue(seen.add(generator.next()), "unexpected collision");
        }
    }

    @Test
    void rejectsInvalidFormats() {
        assertFalse(ReferenceNumberGenerator.isValidFormat(null));
        assertFalse(ReferenceNumberGenerator.isValidFormat("CSP-2026-00001234"));
        assertFalse(ReferenceNumberGenerator.isValidFormat("CSP-2026-ABCDEFG"));
        assertFalse(ReferenceNumberGenerator.isValidFormat("csp-2026-ABCDEFGH"));
    }
}
