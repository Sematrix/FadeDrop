package de.sematrix.fadedrop.model;

import java.time.Instant;

public record MessageReference(String token, Instant expiresAt) {}
