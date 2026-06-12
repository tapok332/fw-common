package kh.karazin.foodwise.common.exception;

import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;

/**
 * Unified error code registry for all microservices.
 */
@AllArgsConstructor
public enum FoodWiseErrorCode implements ErrorCode {

    UNKNOWN_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "unknownError", "%s"),
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "userNotFound", "User with id: %s not found"),
    USER_ALREADY_EXISTS(HttpStatus.BAD_REQUEST, "userAlreadyExists", "User with id: %s already exists"),
    UNAUTHORIZED_ERROR(HttpStatus.UNAUTHORIZED, "unauthorizedError", "%s"),
    FILE_UPLOAD_FAILED(HttpStatus.BAD_REQUEST, "fileUploadFailed", "%s"),
    ENTITY_NOT_FOUND(HttpStatus.NOT_FOUND, "entityNotFound", "%s"),
    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "invalidRequest", "%s"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "forbidden", "%s"),
    RESOURCE_UNAVAILABLE(HttpStatus.CONFLICT, "resourceUnavailable", "%s"),
    SERVICE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "serviceUnavailable", "%s"),
    PAYMENT_FAILED(HttpStatus.PAYMENT_REQUIRED, "paymentFailed", "%s"),
    ORDER_BELOW_MINIMUM(HttpStatus.UNPROCESSABLE_ENTITY, "orderBelowMinimum", "%s"),
    DUPLICATE_REQUEST(HttpStatus.CONFLICT, "duplicateRequest", "%s");

    private final HttpStatus httpStatus;
    private final String message;
    private final String description;

    @Override
    public HttpStatus getHttpStatus() {
        return httpStatus;
    }

    @Override
    public String getMessage() {
        return message;
    }

    @Override
    public String getDescription() {
        return description;
    }

    @Override
    public String getDescription(Object... params) {
        if (params != null && params.length > 0) {
            return String.format(description, params);
        }
        return description;
    }
}
