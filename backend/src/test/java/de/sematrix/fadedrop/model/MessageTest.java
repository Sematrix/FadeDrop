package de.sematrix.fadedrop.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MessageTest {

    @Test
    void messageExpiresAtItsDeadline() {
        Instant createdAt = Instant.now();
        Instant expiresAt = createdAt.plus(1, ChronoUnit.DAYS);
        Message message = new Message(createdAt, expiresAt, false, null);

        assertFalse(message.expiredAt(expiresAt.minusMillis(1)));
        assertTrue(message.expiredAt(expiresAt));
    }
}
