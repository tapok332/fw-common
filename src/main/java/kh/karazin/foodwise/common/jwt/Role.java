package kh.karazin.foodwise.common.jwt;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.GrantedAuthority;

/**
 * FoodWise user roles.
 */
@RequiredArgsConstructor
public enum Role implements GrantedAuthority {
    ADMIN("ADMIN"),
    CLIENT("CLIENT"),
    WORKER("WORKER");

    private final String value;

    @Override
    public String getAuthority() {
        return "ROLE_" + value;
    }
}
