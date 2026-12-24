package de.sematrix.fadedrop.scheduler;

import de.sematrix.fadedrop.exception.MessageNotFoundException;
import de.sematrix.fadedrop.exception.StorageUnavailableException;
import de.sematrix.fadedrop.repository.MessageRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;

@Component
public class MessageCleanup {
    private static final Logger log = LoggerFactory.getLogger(MessageCleanup.class);
    private final MessageRepository repository;
    private final Clock clock;

    public MessageCleanup(MessageRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Scheduled(fixedRate = 60_000)
    public void run() {
        try {
            repository.forEachExpired(clock.instant(), this::deleteExpired);
        } catch (RuntimeException e) {
            log.error("Cleanup interrupted ({}). Will retry on the next run.", diagnostic(e));
        }
    }

    private void deleteExpired(String name, String etag) {
        try {
            repository.delete(name, etag);
        } catch (MessageNotFoundException ignored) {
            // Another request already removed or replaced this version.
        } catch (RuntimeException e) {
            log.warn("Message deletion failed ({}). Will retry on the next run.", diagnostic(e));
        }
    }

    private static String diagnostic(RuntimeException error) {
        return error instanceof StorageUnavailableException storage
                ? storage.diagnostic() : error.getClass().getSimpleName();
    }
}
