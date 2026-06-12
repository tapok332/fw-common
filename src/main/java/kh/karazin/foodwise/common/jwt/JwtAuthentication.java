package kh.karazin.foodwise.common.jwt;

import lombok.Getter;
import lombok.Setter;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.Collection;
import java.util.HashSet;

/**
 * Authentication implementation based on JWT claims.
 */
@Getter
@Setter
public class JwtAuthentication implements Authentication {

    private boolean authenticated;
    private String username;
    private String firstName;
    private Authorities userAuthorities;

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        var result = new HashSet<GrantedAuthority>();
        if (userAuthorities != null && userAuthorities.getRoles() != null) {
            userAuthorities.getRoles().stream()
                    .map(role -> new SimpleGrantedAuthority(role.getAuthority()))
                    .forEach(result::add);
        }
        if (userAuthorities != null && userAuthorities.getGrants() != null) {
            userAuthorities.getGrants().stream()
                    .map(SimpleGrantedAuthority::new)
                    .forEach(result::add);
        }
        return result;
    }

    @Override
    public Object getCredentials() { return null; }

    @Override
    public Object getDetails() { return null; }

    @Override
    public Object getPrincipal() { return username; }

    @Override
    public boolean isAuthenticated() { return authenticated; }

    @Override
    public void setAuthenticated(boolean isAuthenticated) { this.authenticated = isAuthenticated; }

    @Override
    public String getName() { return firstName; }
}
