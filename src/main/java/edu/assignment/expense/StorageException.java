package edu.assignment.expense;

/** Storage failures are shown as a concise CLI message with exit code 1. */
public final class StorageException extends RuntimeException {
    public StorageException(String message, Exception cause) {
        super(message, cause);
    }
}
