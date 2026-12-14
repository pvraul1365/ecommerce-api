package net.javaguides.ecommerce.exception;

/** The caller may not perform this action. Mapped to 403 Forbidden. */
public class AccessDeniedException extends RuntimeException {

    public AccessDeniedException(String message) {
        super(message);
    }
}
