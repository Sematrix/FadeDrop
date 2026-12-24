package de.sematrix.fadedrop.repository;

import com.azure.core.exception.AzureException;
import com.azure.core.util.BinaryData;
import com.azure.core.util.Context;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.models.BlobErrorCode;
import com.azure.storage.blob.models.BlobItem;
import com.azure.storage.blob.models.BlobListDetails;
import com.azure.storage.blob.models.BlobProperties;
import com.azure.storage.blob.models.BlobRequestConditions;
import com.azure.storage.blob.models.BlobStorageException;
import com.azure.storage.blob.models.ListBlobsOptions;
import com.azure.storage.blob.options.BlobParallelUploadOptions;
import de.sematrix.fadedrop.exception.MessageNotFoundException;
import de.sematrix.fadedrop.exception.StorageUnavailableException;
import de.sematrix.fadedrop.exception.StorageUnavailableException.Operation;
import de.sematrix.fadedrop.model.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.concurrent.TimeoutException;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

@Repository
public class MessageRepository {
    private static final Logger log = LoggerFactory.getLogger(MessageRepository.class);
    private static final String PREFIX = "messages/";
    private final BlobContainerClient container;

    public MessageRepository(BlobContainerClient container) {
        this.container = container;
    }

    public record Stored(String name, String etag, Message message) {}

    public void create(String id, Message message, byte[] content) {
        var upload = new BlobParallelUploadOptions(BinaryData.fromBytes(content))
                .setMetadata(MessageMetadata.encode(message))
                .setRequestConditions(new BlobRequestConditions().setIfNoneMatch("*"));
        execute(Operation.CREATE, () -> container.getBlobClient(PREFIX + id)
                .uploadWithResponse(upload, null, Context.NONE));
    }

    public Stored find(String id) {
        String name = PREFIX + id;
        BlobProperties properties = execute(Operation.FIND, () -> container.getBlobClient(name).getProperties());
        return new Stored(name, properties.getETag(), MessageMetadata.decode(properties.getMetadata()));
    }

    public byte[] read(Stored stored) {
        return execute(Operation.READ, () -> container.getBlobClient(stored.name())
                .downloadContentWithResponse(null, matching(stored.etag()), null, Context.NONE)
                .getValue().toBytes());
    }

    public void delete(Stored stored) {
        delete(stored.name(), stored.etag());
    }

    public void delete(String name, String etag) {
        execute(Operation.DELETE, () -> container.getBlobClient(name)
                .deleteWithResponse(null, matching(etag), null, Context.NONE));
    }

    public void forEachExpired(Instant now, BiConsumer<String, String> remove) {
        var options = new ListBlobsOptions().setPrefix(PREFIX)
                .setDetails(new BlobListDetails().setRetrieveMetadata(true));
        // Azure loads subsequent pages during iteration.
        execute(Operation.LIST, () -> {
            for (var item : container.listBlobs(options, null)) {
                if (expired(item, now)) {
                    remove.accept(item.getName(), item.getProperties().getETag());
                }
            }
            return null;
        });
    }

    private static boolean expired(BlobItem item, Instant now) {
        try {
            return !now.isBefore(MessageMetadata.expiresAt(item.getMetadata()));
        } catch (IllegalArgumentException | DateTimeParseException e) {
            log.error("Skipping message with invalid expiration during cleanup");
            return false;
        }
    }

    private static <T> T execute(Operation operation, Supplier<T> request) {
        try {
            return request.get();
        } catch (BlobStorageException e) {
            if (missingOrChanged(operation, e)) {
                throw new MessageNotFoundException();
            }
            throw new StorageUnavailableException(operation, e.getStatusCode(), e);
        } catch (RuntimeException e) {
            // The synchronous SDK can wrap transport failures in a runtime exception.
            for (Throwable cause = e; cause != null; cause = cause.getCause()) {
                if (cause instanceof AzureException || cause instanceof IOException || cause instanceof TimeoutException) {
                    throw new StorageUnavailableException(operation, null, cause);
                }
            }
            throw e;
        }
    }

    private static boolean missingOrChanged(Operation operation, BlobStorageException error) {
        boolean missing = error.getStatusCode() == 404 && BlobErrorCode.BLOB_NOT_FOUND.equals(error.getErrorCode());
        return switch (operation) {
            case FIND -> missing;
            case READ, DELETE -> missing || (error.getStatusCode() == 412
                    && BlobErrorCode.CONDITION_NOT_MET.equals(error.getErrorCode()));
            case CREATE, LIST -> false;
        };
    }

    private static BlobRequestConditions matching(String etag) {
        return new BlobRequestConditions().setIfMatch(etag);
    }
}
