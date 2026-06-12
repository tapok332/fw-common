package kh.karazin.foodwise.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Interface for FoodWise error codes.
 */
public interface ErrorCode {

    HttpStatus getHttpStatus();

    String getMessage();

    String getDescription();

    String getDescription(Object... params);
}
