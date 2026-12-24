package de.sematrix.fadedrop.model;

import java.time.Instant;

public record Message(Instant createdAt, Instant expiresAt, boolean singleUse, Protection protection) {
    public boolean expiredAt(Instant now) {
        return !now.isBefore(expiresAt);
    }
}
