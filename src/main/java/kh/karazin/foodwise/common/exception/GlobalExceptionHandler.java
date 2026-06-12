package kh.karazin.foodwise.common.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Global exception handler for all microservices.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(FoodWiseException.class)
    public ResponseEntity<ErrorDetails> handleFoodWiseException(FoodWiseException e) {
        log.error("FoodWiseException: {}", e.getMessage(), e);
        return ResponseEntity
                .status(e.getErrorDetails().httpStatus().value())
                .body(e.getErrorDetails());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorDetails> handleValidationException(MethodArgumentNotValidException e) {
        log.warn("Validation error: {}", e.getMessage());
        var fieldError = e.getBindingResult().getFieldError();
        String message = fieldError != null ? fieldError.getDefaultMessage() : e.getMessage();
        return ResponseEntity
                .status(FoodWiseErrorCode.INVALID_REQUEST.getHttpStatus())
                .body(ErrorDetails.ofWithDescription(FoodWiseErrorCode.INVALID_REQUEST, message));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorDetails> handleNotReadable(HttpMessageNotReadableException e) {
        // Malformed JSON or an unparseable value (e.g. an unknown enum token) fails
        // before bean validation runs. Treat as a client error; do not echo the raw
        // parser message, which may contain the submitted payload.
        log.warn("Unreadable request body: {}", e.getMostSpecificCause().getMessage());
        return ResponseEntity
                .status(FoodWiseErrorCode.INVALID_REQUEST.getHttpStatus())
                .body(ErrorDetails.ofWithDescription(
                        FoodWiseErrorCode.INVALID_REQUEST, "Malformed or invalid request body"));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorDetails> handleIllegalArgument(IllegalArgumentException e) {
        log.warn("IllegalArgumentException: {}", e.getMessage());
        return ResponseEntity
                .status(FoodWiseErrorCode.INVALID_REQUEST.getHttpStatus())
                .body(ErrorDetails.ofWithDescription(FoodWiseErrorCode.INVALID_REQUEST, e.getMessage()));
    }

    @ExceptionHandler({AuthorizationDeniedException.class, AccessDeniedException.class})
    public ResponseEntity<ErrorDetails> handleAccessDenied(RuntimeException e) {
        log.warn("Access denied: {}", e.getMessage());
        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(ErrorDetails.ofWithDescription(FoodWiseErrorCode.UNKNOWN_ERROR, "Access denied"));
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorDetails> handleAuthentication(AuthenticationException e) {
        log.warn("Authentication failed: {}", e.getMessage());
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(ErrorDetails.ofWithDescription(FoodWiseErrorCode.UNKNOWN_ERROR, "Authentication required"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorDetails> handleGenericException(Exception e) {
        log.error("Unexpected error [{}]: {}", e.getClass().getSimpleName(), e.getMessage(), e);
        return ResponseEntity
                .status(FoodWiseErrorCode.UNKNOWN_ERROR.getHttpStatus())
                .body(ErrorDetails.ofWithDescription(FoodWiseErrorCode.UNKNOWN_ERROR, "Internal server error"));
    }
}
