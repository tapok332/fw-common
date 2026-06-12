package kh.karazin.foodwise.common.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.Getter;
import lombok.NonNull;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

import javax.crypto.SecretKey;
import java.security.PublicKey;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
public class JwtProvider {

    private final SecretKey jwtAccessSecret;
    private final SecretKey jwtRefreshSecret;
    private final long accessExpirationMinutes;
    private final long refreshExpirationDays;

    @Setter
    @Getter
    private Instant accessTokenExpDate;

    @Setter
    @Getter
    private Instant refreshTokenExpDate;

    public JwtProvider(String accessSecret, String refreshSecret,
                       long accessExpirationMinutes, long refreshExpirationDays) {
        this.jwtAccessSecret = Keys.hmacShaKeyFor(Decoders.BASE64.decode(accessSecret));
        this.jwtRefreshSecret = Keys.hmacShaKeyFor(Decoders.BASE64.decode(refreshSecret));
        this.accessExpirationMinutes = accessExpirationMinutes;
        this.refreshExpirationDays = refreshExpirationDays;
    }

    public String generateAccessToken(String subject, Authorities authorities) {
        Instant expInstant = LocalDateTime.now()
                .plusMinutes(accessExpirationMinutes)
                .atZone(ZoneId.systemDefault())
                .toInstant();
        setAccessTokenExpDate(expInstant);

        return Jwts.builder()
                .subject(subject)
                .expiration(Date.from(expInstant))
                .signWith(jwtAccessSecret)
                .claim("roles", authorities.getRoles().stream()
                        .map(Role::name)
                        .collect(Collectors.toSet()))
                .claim("authorities", authorities.getGrants())
                .claim("username", subject)
                .compact();
    }

    public String generateRefreshToken(@NonNull String subject) {
        Instant expInstant = LocalDateTime.now()
                .plusDays(refreshExpirationDays)
                .atZone(ZoneId.systemDefault())
                .toInstant();
        setRefreshTokenExpDate(expInstant);

        return Jwts.builder()
                .subject(subject)
                .id(UUID.randomUUID().toString())
                .expiration(Date.from(expInstant))
                .signWith(jwtRefreshSecret)
                .compact();
    }

    public boolean validateAccessToken(@NonNull String token) {
        return validateToken(token, jwtAccessSecret);
    }

    public boolean validateRefreshToken(@NonNull String token) {
        return validateToken(token, jwtRefreshSecret);
    }

    public Claims getAccessClaims(@NonNull String token) {
        return getClaims(token, jwtAccessSecret);
    }

    public Claims getRefreshClaims(@NonNull String token) {
        return getClaims(token, jwtRefreshSecret);
    }

    private boolean validateToken(@NonNull String token, @NonNull SecretKey secret) {
        try {
            getClaimsJws(token, secret);
            return true;
        } catch (ExpiredJwtException e) {
            log.error("JWT expired", e);
        } catch (UnsupportedJwtException e) {
            log.error("Unsupported JWT", e);
        } catch (MalformedJwtException e) {
            log.error("Malformed JWT", e);
        } catch (Exception e) {
            log.error("Invalid token", e);
        }
        return false;
    }

    private Claims getClaims(@NonNull String token, @NonNull SecretKey secret) {
        return getClaimsJws(token, secret).getPayload();
    }

    private Jws<Claims> getClaimsJws(String token, SecretKey secret) {
        return Jwts.parser()
                .verifyWith(secret)
                .build()
                .parseSignedClaims(token);
    }
}
