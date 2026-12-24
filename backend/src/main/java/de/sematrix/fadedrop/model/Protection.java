package de.sematrix.fadedrop.model;

import java.security.MessageDigest;
import java.util.Base64;

public record Protection(String salt, String iv, String proofHash, boolean keyInLink) {
    private static final int SALT_BYTES = 16;
    private static final int IV_BYTES = 12;
    private static final int PROOF_HASH_BYTES = 32;

    public boolean hasValidParameters() {
        return hasLength(salt, SALT_BYTES) && hasLength(iv, IV_BYTES) && hasLength(proofHash, PROOF_HASH_BYTES);
    }

    public boolean matchesProofHash(byte[] candidate) {
        byte[] expected = Base64.getDecoder().decode(proofHash);
        if (expected.length != PROOF_HASH_BYTES) {
            throw new IllegalStateException("Invalid stored proof hash");
        }
        return MessageDigest.isEqual(expected, candidate);
    }

    private static boolean hasLength(String encoded, int bytes) {
        try {
            return encoded != null && Base64.getDecoder().decode(encoded).length == bytes;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
