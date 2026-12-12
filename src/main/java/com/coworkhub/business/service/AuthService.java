package com.coworkhub.business.service;

import com.coworkhub.business.dto.LoginRequest;
import com.coworkhub.business.dto.LoginResponse;
import com.coworkhub.business.dto.UserProfileResponse;
import org.springframework.security.core.Authentication;

public interface AuthService {

    LoginResponse login(LoginRequest request);

    UserProfileResponse getProfile(Authentication authentication);
}
