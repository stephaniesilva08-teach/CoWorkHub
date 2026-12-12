package com.coworkhub.config.security;

import com.coworkhub.persistence.entity.Role;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * Principal autenticado de CoWorkHub. Lleva el rol y, cuando corresponde, el id del miembro.
 */
public class AuthenticatedUser implements UserDetails {

    private final Long accountId;
    private final String username;
    private final String password;
    private final Role role;
    private final Long memberId;

    public AuthenticatedUser(Long accountId, String username, String password, Role role, Long memberId) {
        this.accountId = accountId;
        this.username = username;
        this.password = password;
        this.role = role;
        this.memberId = memberId;
    }

    public Long getAccountId() {
        return accountId;
    }

    public Role getRole() {
        return role;
    }

    public Long getMemberId() {
        return memberId;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }
}
