package de.sematrix.fadedrop.service;

import de.sematrix.fadedrop.exception.InvalidMessageException;
import de.sematrix.fadedrop.exception.InvalidProofException;
import de.sematrix.fadedrop.exception.MessageNotFoundException;
import de.sematrix.fadedrop.exception.MessageTooLargeException;
import de.sematrix.fadedrop.model.Message;
import de.sematrix.fadedrop.model.MessageReference;
import de.sematrix.fadedrop.model.Protection;
import de.sematrix.fadedrop.repository.MessageRepository;
import de.sematrix.fadedrop.repository.MessageRepository.Stored;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class MessageService {
    private static final int MAX_BYTES = 1_048_576;
    private static final int MAX_DAYS = 30;
    private static final int GCM_TAG_BYTES = 16;
    private static final int PROOF_BYTES = 32;
    private static final Pattern UUID_V4 = Pattern.compile(
            "[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}", Pattern.CASE_INSENSITIVE);
    private final MessageRepository repository;
    private final Clock clock;

    public MessageService(MessageRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    public MessageReference create(byte[] content, Integer lifetimeDays, Protection protection) {
        int days = lifetimeDays == null ? MAX_DAYS : lifetimeDays;
        if (days < 1 || days > MAX_DAYS) {
            throw new InvalidMessageException();
        }
        validate(content, protection);
        Instant now = clock.instant();
        var message = new Message(now, now.plus(days, ChronoUnit.DAYS), lifetimeDays == null, protection);
        String token = UUID.randomUUID().toString();
        repository.create(blobId(token), message, content);
        return new MessageReference(token, message.expiresAt());
    }

    public Message inspect(String token) {
        return lookup(token).message();
    }

    public byte[] open(String token, String proof) {
        Stored stored = lookup(token);
        verifyProof(proof, stored.message().protection());
        byte[] content = repository.read(stored);
        checkExpiry(stored.message());
        if (stored.message().singleUse()) {
            // Only the request that successfully deletes this exact version may return its bytes.
            repository.delete(stored);
        }
        return content;
    }

    private static void verifyProof(String proof, Protection protection) {
        if (proof == null) {
            throw new InvalidProofException();
        }
        byte[] supplied;
        try {
            supplied = Base64.getDecoder().decode(proof);
        } catch (IllegalArgumentException e) {
            throw new InvalidProofException();
        }
        if (supplied.length != PROOF_BYTES || !protection.matchesProofHash(hash(supplied))) {
            throw new InvalidProofException();
        }
    }

    private Stored lookup(String token) {
        Stored stored = repository.find(blobId(token));
        checkExpiry(stored.message());
        return stored;
    }

    private static String blobId(String token) {
        if (token == null || !UUID_V4.matcher(token).matches()) {
            throw new MessageNotFoundException();
        }
        String canonical = UUID.fromString(token).toString();
        return HexFormat.of().formatHex(hash(canonical.getBytes(StandardCharsets.US_ASCII)));
    }

    private void checkExpiry(Message message) {
        if (message.expiredAt(clock.instant())) {
            throw new MessageNotFoundException();
        }
    }

    private static void validate(byte[] content, Protection protection) {
        if (content == null) {
            throw new InvalidMessageException();
        }
        int size = content.length - (protection == null ? 0 : GCM_TAG_BYTES);
        if (size > MAX_BYTES) {
            throw new MessageTooLargeException();
        }
        if (size < 1 || protection == null || !protection.hasValidParameters()) {
            throw new InvalidMessageException();
        }
    }

    private static byte[] hash(byte[] bytes) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
