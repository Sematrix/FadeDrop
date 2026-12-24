package de.sematrix.fadedrop.exception;

public final class StorageUnavailableException extends RuntimeException {
    public enum Operation { CREATE, FIND, READ, DELETE, LIST }

    private final Operation operation;
    private final Integer status;

    public StorageUnavailableException(Operation operation, Integer status, Throwable cause) {
        super("Message storage unavailable", cause);
        this.operation = operation;
        this.status = status;
    }

    // SDK exception messages can contain request URLs and credentials.
    public String diagnostic() {
        return operation + " " + (status == null ? getCause().getClass().getSimpleName() : "HTTP " + status);
    }
}
