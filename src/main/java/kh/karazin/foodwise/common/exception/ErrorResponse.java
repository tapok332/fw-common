package kh.karazin.foodwise.common.exception;

import java.util.List;

/**
 * Standard error response.
 */
public record ErrorResponse(List<ErrorDetails> errors) {

    public static ErrorResponse of(ErrorDetails errorDetails) {
        return new ErrorResponse(List.of(errorDetails));
    }
}
