package kh.karazin.foodwise.common.jwt;

/**
 * Internal carrier for a freshly issued access/refresh token pair.
 *
 * <p>NOT a wire DTO: since ADR 0013 the refresh token must never be serialized
 * into an HTTP response body — controllers split this pair into an
 * access-token-only body plus an httpOnly refresh cookie.
 */
public record JwtResponse(
        TokenModel accessToken,
        TokenModel refreshToken
) {}
