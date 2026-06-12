package kh.karazin.foodwise.common.exception;

import lombok.Getter;

/**
 * Base exception for all FoodWise microservices.
 */
@Getter
public class FoodWiseException extends RuntimeException {

    private final ErrorDetails errorDetails;

    private FoodWiseException(ErrorDetails errorDetails, Exception cause) {
        super(formatMessage(errorDetails), cause);
        this.errorDetails = errorDetails;
    }

    private FoodWiseException(ErrorDetails errorDetails) {
        this(errorDetails, null);
    }

    public static FoodWiseException error(ErrorCode errorCode) {
        return new FoodWiseException(ErrorDetails.of(errorCode));
    }

    public static FoodWiseException error(ErrorCode errorCode, Exception cause) {
        return new FoodWiseException(ErrorDetails.of(errorCode), cause);
    }

    public static FoodWiseException errorWithDescription(ErrorCode errorCode, Object... description) {
        return new FoodWiseException(ErrorDetails.ofWithDescription(errorCode, description));
    }

    public static FoodWiseException errorWithMessage(ErrorCode errorCode, String message) {
        return new FoodWiseException(ErrorDetails.ofWithMessage(errorCode, message));
    }

    private static String formatMessage(ErrorDetails details) {
        if (details == null) return "";
        var sb = new StringBuilder(details.message()).append(": ");
        sb.append(details.description() != null ? details.description() : "no description");
        return sb.toString();
    }
}
