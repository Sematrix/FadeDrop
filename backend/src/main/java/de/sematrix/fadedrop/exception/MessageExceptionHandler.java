package de.sematrix.fadedrop.exception;

import de.sematrix.fadedrop.controller.MessageController;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.HandlerMethod;

import java.util.UUID;

@RestControllerAdvice(assignableTypes = MessageController.class)
public class MessageExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(MessageExceptionHandler.class);
    private static final String REQUEST_ID = "X-Request-Id";

    @ExceptionHandler(InvalidMessageException.class)
    ResponseEntity<Void> invalidMessage() {
        return ResponseEntity.badRequest().build();
    }

    @ExceptionHandler(InvalidProofException.class)
    ResponseEntity<Void> invalidProof() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
    }

    @ExceptionHandler(MessageNotFoundException.class)
    ResponseEntity<Void> notFound() {
        return ResponseEntity.notFound().build();
    }

    @ExceptionHandler(MessageTooLargeException.class)
    ResponseEntity<Void> tooLarge() {
        return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE).build();
    }

    @ExceptionHandler(StorageUnavailableException.class)
    ResponseEntity<Void> unavailable(StorageUnavailableException error) {
        String id = UUID.randomUUID().toString();
        log.error("Message storage failed (requestId={}, {})", id, error.diagnostic());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).header(REQUEST_ID, id).build();
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Void> unexpected(Exception error, HandlerMethod handler) {
        String id = UUID.randomUUID().toString();
        log.error("Unexpected message failure (requestId={}, operation={}, type={})",
                id, handler.getMethod().getName(), error.getClass().getSimpleName());
        return ResponseEntity.internalServerError().header(REQUEST_ID, id).build();
    }
}
