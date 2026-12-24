package de.sematrix.fadedrop.repository;

import de.sematrix.fadedrop.model.Message;
import de.sematrix.fadedrop.model.Protection;

import java.time.Instant;
import java.util.Map;

final class MessageMetadata {
    private static final String CREATED_AT = "created";
    private static final String EXPIRES_AT = "expires";
    private static final String SINGLE_USE = "single";
    private static final String SALT = "salt";
    private static final String IV = "iv";
    private static final String PROOF_HASH = "proofhash";
    private static final String KEY_IN_LINK = "keyinlink";

    private MessageMetadata() {}

    static Map<String, String> encode(Message message) {
        Protection protection = message.protection();
        return Map.of(CREATED_AT, message.createdAt().toString(),
                EXPIRES_AT, message.expiresAt().toString(),
                SINGLE_USE, Boolean.toString(message.singleUse()),
                SALT, protection.salt(),
                IV, protection.iv(),
                PROOF_HASH, protection.proofHash(),
                KEY_IN_LINK, Boolean.toString(protection.keyInLink()));
    }

    static Message decode(Map<String, String> metadata) {
        Protection protection = new Protection(required(metadata, SALT),
                required(metadata, IV),
                required(metadata, PROOF_HASH),
                flag(metadata, KEY_IN_LINK));
        return new Message(Instant.parse(required(metadata, CREATED_AT)),
                expiresAt(metadata),
                flag(metadata, SINGLE_USE),
                protection);
    }

    static Instant expiresAt(Map<String, String> metadata) {
        return Instant.parse(required(metadata, EXPIRES_AT));
    }

    private static String required(Map<String, String> metadata, String key) {
        String value = metadata == null ? null : metadata.get(key);
        if (value == null) {
            throw new IllegalArgumentException("Missing message metadata field " + key);
        }
        return value;
    }

    private static boolean flag(Map<String, String> metadata, String key) {
        return switch (required(metadata, key)) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new IllegalArgumentException("Invalid boolean metadata field " + key);
        };
    }
}
