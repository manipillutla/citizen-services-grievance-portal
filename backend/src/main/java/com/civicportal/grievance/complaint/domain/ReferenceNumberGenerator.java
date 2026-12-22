package com.civicportal.grievance.complaint.domain;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Random;
import java.util.regex.Pattern;

/**
 * Generates public complaint reference numbers (SRS FR-04.04, FD-18, BR-23).
 *
 * <p>Format {@code CSP-YYYY-XXXXXXXX}: the year in the portal time zone, then 8 random characters drawn
 * from an unambiguous 31-character alphabet (digits 2-9 and letters A-Z without I, L and O, so no
 * 0/O or 1/I/L confusion). The value is non-sequential. It is only a lookup key and never grants access.
 * Uniqueness is guaranteed by a database unique constraint; the caller retries on a collision.
 */
public final class ReferenceNumberGenerator {

    public static final String ALPHABET = "23456789ABCDEFGHJKMNPQRSTUVWXYZ";
    public static final int RANDOM_LENGTH = 8;
    public static final String PREFIX = "CSP";
    public static final Pattern FORMAT = Pattern.compile("^CSP-\\d{4}-[23456789ABCDEFGHJKMNPQRSTUVWXYZ]{8}$");

    private final Random random;
    private final Clock clock;
    private final ZoneId zone;

    public ReferenceNumberGenerator() {
        this(new SecureRandom(), Clock.systemUTC(), ZoneId.of("Asia/Kolkata"));
    }

    public ReferenceNumberGenerator(Random random, Clock clock, ZoneId zone) {
        this.random = random;
        this.clock = clock;
        this.zone = zone;
    }

    public String next() {
        int year = ZonedDateTime.now(clock.withZone(zone)).getYear();
        StringBuilder sb = new StringBuilder(PREFIX.length() + 1 + 4 + 1 + RANDOM_LENGTH);
        sb.append(PREFIX).append('-').append(year).append('-');
        for (int i = 0; i < RANDOM_LENGTH; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }

    public static boolean isValidFormat(String candidate) {
        return candidate != null && FORMAT.matcher(candidate).matches();
    }
}
