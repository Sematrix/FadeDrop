package de.sematrix.fadedrop.reader;

import de.sematrix.fadedrop.exception.InvalidMessageException;
import de.sematrix.fadedrop.exception.MessageTooLargeException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;

public final class MessageRequestReader {
    private static final int MAX_REQUEST_BYTES = 2 * 1024 * 1024;
    private final JsonMapper mapper;

    public MessageRequestReader(JsonMapper mapper) {
        this.mapper = mapper;
    }

    public <T> T read(InputStream input, Class<T> type) throws IOException {
        // Limit chunked requests even when Content-Length is absent.
        byte[] body = input.readNBytes(MAX_REQUEST_BYTES + 1);
        if (body.length > MAX_REQUEST_BYTES) {
            throw new MessageTooLargeException();
        }
        try {
            T value = mapper.readValue(body, type);
            if (value == null) {
                throw new InvalidMessageException();
            }
            return value;
        } catch (JacksonException e) {
            throw new InvalidMessageException();
        }
    }
}
