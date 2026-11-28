package ma.uir.awd.service.exception;

/** A business rule was violated (conflict, invalid state, bad input...). Mapped to HTTP 400. */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) { super(message); }
}
