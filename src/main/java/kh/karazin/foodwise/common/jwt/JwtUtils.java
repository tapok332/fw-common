package kh.karazin.foodwise.common.jwt;

import io.jsonwebtoken.Claims;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Utilities for extracting data from JWT claims.
 */
public final class JwtUtils {

    private JwtUtils() {}

    public static JwtAuthentication generate(Claims claims) {
        var auth = new JwtAuthentication();
        auth.setUserAuthorities(new Authorities(getGrants(claims), getRoles(claims)));
        auth.setFirstName(claims.get("username", String.class));
        auth.setUsername(claims.getSubject());
        return auth;
    }

    @SuppressWarnings("unchecked")
    private static Set<Role> getRoles(Claims claims) {
        List<String> roles = claims.get("roles", List.class);
        if (roles == null) return Collections.emptySet();
        return roles.stream()
                .map(Role::valueOf)
                .collect(Collectors.toSet());
    }

    @SuppressWarnings("unchecked")
    private static Set<String> getGrants(Claims claims) {
        List<String> grants = claims.get("authorities", List.class);
        if (grants == null || grants.isEmpty()) return Collections.emptySet();
        return new HashSet<>(grants);
    }
}
