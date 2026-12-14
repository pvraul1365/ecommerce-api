package net.javaguides.ecommerce.exception;

/** A request that breaks a business rule. Mapped to 422 Unprocessable Entity. */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
