package Future.Jarvis.security;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public record JarvisUserPrincipal(Long userId, String email, String password) implements UserDetails { // Changed userId to Long
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        // TODO: Implement role-based authorities if needed for finer-grained security
        return List.of();
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public String getPassword() {
        return password;
    }

    public Long getId() { // Changed return type to Long
        return userId;
    }
}
