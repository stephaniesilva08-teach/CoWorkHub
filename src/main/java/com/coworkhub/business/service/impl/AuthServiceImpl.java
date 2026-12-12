package com.coworkhub.business.service.impl;

import com.coworkhub.business.dto.LoginRequest;
import com.coworkhub.business.dto.LoginResponse;
import com.coworkhub.business.dto.UserProfileResponse;
import com.coworkhub.business.service.AuthService;
import com.coworkhub.config.security.AuthenticatedUser;
import com.coworkhub.config.security.CustomUserDetailsService;
import com.coworkhub.config.security.JwtService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthServiceImpl implements AuthService {

    private final CustomUserDetailsService userDetailsService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthServiceImpl(
            CustomUserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.userDetailsService = userDetailsService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Override
    public LoginResponse login(LoginRequest request) {
        UserDetails user;
        try {
            user = userDetailsService.loadUserByUsername(request.username().trim());
        } catch (UsernameNotFoundException exception) {
            throw new BadCredentialsException("Usuario o contrasena incorrectos");
        }

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BadCredentialsException("Usuario o contrasena incorrectos");
        }

        AuthenticatedUser authenticatedUser = (AuthenticatedUser) user;
        String token = jwtService.generateToken(authenticatedUser);
        return new LoginResponse(
                token,
                "Bearer",
                jwtService.getExpirationSeconds(),
                authenticatedUser.getUsername(),
                authenticatedUser.getRole(),
                authenticatedUser.getMemberId()
        );
    }

    @Override
    public UserProfileResponse getProfile(Authentication authentication) {
        AuthenticatedUser user = (AuthenticatedUser) authentication.getPrincipal();
        return new UserProfileResponse(user.getUsername(), user.getRole(), user.getMemberId());
    }
}
