package de.sematrix.fadedrop.mapper;

import de.sematrix.fadedrop.dto.Messages.Created;
import de.sematrix.fadedrop.dto.Messages.Details;
import de.sematrix.fadedrop.dto.Messages.Opened;
import de.sematrix.fadedrop.dto.Messages.ProtectionInput;
import de.sematrix.fadedrop.exception.InvalidMessageException;
import de.sematrix.fadedrop.model.Message;
import de.sematrix.fadedrop.model.MessageReference;
import de.sematrix.fadedrop.model.Protection;

import java.util.Base64;

public final class MessageMapper {
    private MessageMapper() {}

    public static byte[] decodeContent(String content) {
        if (content == null) {
            throw new InvalidMessageException();
        }
        try {
            return Base64.getDecoder().decode(content);
        } catch (IllegalArgumentException e) {
            throw new InvalidMessageException();
        }
    }

    public static Protection toProtection(ProtectionInput input) {
        return input == null ? null : new Protection(input.salt(), input.iv(), input.proofHash(), input.keyInLink());
    }

    public static Created toCreated(MessageReference reference) {
        return new Created(reference.token(), reference.expiresAt());
    }

    public static Details toDetails(Message message) {
        Protection protection = message.protection();
        return new Details(message.expiresAt(), message.singleUse(),
                protection.salt(), protection.iv(), protection.keyInLink());
    }

    public static Opened toOpened(byte[] content) {
        return new Opened(Base64.getEncoder().encodeToString(content));
    }
}
