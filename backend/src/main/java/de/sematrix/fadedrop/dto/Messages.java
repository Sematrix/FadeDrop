package de.sematrix.fadedrop.dto;

import java.time.Instant;

public final class Messages {
    private Messages() {}

    // A missing lifetime means single use with a 30-day upper bound.
    public record Create(String content, Integer days, ProtectionInput protection) {}
    public record ProtectionInput(String salt, String iv, String proofHash, boolean keyInLink) {}
    public record Created(String token, Instant expiresAt) {}
    public record Inspect(String token) {}
    public record Details(Instant expiresAt, boolean singleUse, String salt, String iv, boolean keyInLink) {}
    public record Open(String token, String proof) {}
    public record Opened(String content) {}
}
