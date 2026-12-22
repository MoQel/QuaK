package edu.kit.quak.application.common.exceptions;

/** Thrown by a repository when another transaction changed the same record in the meantime. */
public class ConcurrentUpdateException extends RuntimeException {

    public ConcurrentUpdateException(String resourceType, String resourceId, Throwable cause) {
        super("%s '%s' was changed concurrently.".formatted(resourceType, resourceId), cause);
    }
}
