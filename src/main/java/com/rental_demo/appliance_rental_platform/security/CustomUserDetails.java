package com.rental.platform.security;

import com.rental.platform.entity.Users;
import com.rental.platform.enums.UserRoles;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

public record CustomUserDetails(Users user) implements UserDetails {
    public Long getId() { return user.getId(); }
    public UserRoles role() { return user.getRole(); }
    public boolean isAdmin() { return role() == UserRoles.ADMIN || role() == UserRoles.SUPER_ADMIN; }

    @Override public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role().name()));
    }
    @Override public String getPassword() { return user.getPassword(); }
    @Override public String getUsername() { return user.getEmail(); }
    @Override public boolean isEnabled() { return Boolean.TRUE.equals(user.getIsActive()); }
}
