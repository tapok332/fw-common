package kh.karazin.foodwise.common.jwt;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;

/**
 * Token model with expiration date.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TokenModel(
        String tokenValue,
        Instant expDate
) {}
