package kh.karazin.foodwise.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Error details for client response.
 */
public record ErrorDetails(HttpStatus httpStatus, String message, String description) {

    public static ErrorDetails of(ErrorCode errorCode) {
        return new ErrorDetails(errorCode.getHttpStatus(), errorCode.getMessage(), errorCode.getDescription());
    }

    public static ErrorDetails ofWithDescription(ErrorCode errorCode, Object... description) {
        return new ErrorDetails(errorCode.getHttpStatus(), errorCode.getMessage(),
                errorCode.getDescription(description));
    }

    public static ErrorDetails ofWithMessage(ErrorCode errorCode, String message) {
        return new ErrorDetails(errorCode.getHttpStatus(), message, errorCode.getDescription());
    }
}
