package ru.ilya.auth.util;

import lombok.Getter;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import ru.ilya.auth.entity.Account;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Getter
public class UserDetailsImpl implements UserDetails, org.springframework.security.core.CredentialsContainer, java.io.Serializable {

    private final UUID userId;
    private String password;
    private final boolean enabled;

    public UserDetailsImpl(UUID usedId, String password, boolean enabled) {
        this.userId = usedId;
        this.password = password;
        this.enabled = enabled;
    }

    @Override
    public void eraseCredentials() {
        password = null;
    }

    @Override
    @NullMarked
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of();
    }

    @Override
    public @Nullable String getPassword() {
        return password;
    }

    @Override
    @NullMarked
    public String getUsername() {
        return userId.toString();
    }
}
