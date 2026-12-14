package net.javaguides.ecommerce.exception;

/** A create or update would duplicate a unique value. Mapped to 409 Conflict. */
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String resource, String field, Object value) {
        super(resource + " already exists with " + field + ": " + value);
    }
}
