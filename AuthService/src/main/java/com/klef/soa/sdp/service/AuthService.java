package com.klef.soa.sdp.service;

import org.springframework.security.core.userdetails.UserDetails;

import com.klef.soa.sdp.dto.AuthRequest;
import com.klef.soa.sdp.dto.AuthResponse;
import com.klef.soa.sdp.dto.LoginRequest;
import com.klef.soa.sdp.dto.RefreshTokenRequest;

public interface AuthService {

    AuthResponse register(AuthRequest request);

    AuthResponse authLogin(LoginRequest request);

    AuthResponse refreshToken(RefreshTokenRequest request);

    UserDetails loadUserByUsername(String username);
}
