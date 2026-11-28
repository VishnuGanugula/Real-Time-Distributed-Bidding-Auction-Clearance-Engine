package com.klef.soa.sdp.service;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.klef.soa.sdp.dto.AuthRequest;
import com.klef.soa.sdp.dto.AuthResponse;
import com.klef.soa.sdp.dto.LoginRequest;
import com.klef.soa.sdp.dto.RefreshTokenRequest;
import com.klef.soa.sdp.entity.Auth;
import com.klef.soa.sdp.entity.Role;
import com.klef.soa.sdp.exception.UnauthorizedException;
import com.klef.soa.sdp.repository.AuthRepository;
import com.klef.soa.sdp.security.JwtUtil;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthServiceimpl implements AuthService {

    private final AuthRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    @Override
    public AuthResponse register(AuthRequest request) {
        if (repository.findByEmail(request.getEmail()).isPresent()) {
            throw new IllegalArgumentException("Email is already registered");
        }
        if (repository.findByContact(request.getContact()).isPresent()) {
            throw new IllegalArgumentException("Contact number is already registered");
        }

        // Role input is shown for API clarity, but public registration can create USER accounts only.
        Auth auth = Auth.builder()
                .name(request.getName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .contact(request.getContact())
                .role(Role.USER)
                .build();

        Auth savedAuth = repository.save(auth);
        return mapToResponse(savedAuth, null, null);
    }

    @Override
    public AuthResponse authLogin(LoginRequest request) {
        Auth auth = repository.findByEmail(request.getEmail())
                .filter(foundUser -> passwordEncoder.matches(request.getPassword(), foundUser.getPassword()))
                .orElseThrow(() -> new UnauthorizedException("Invalid Email or Password"));

        String accessToken = jwtUtil.generateToken(auth);
        String refreshToken = jwtUtil.generateRefreshToken(auth);
        return mapToResponse(auth, accessToken, refreshToken);
    }

    @Override
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        String token = request.getRefreshToken();
        try {
            if (!jwtUtil.validateRefreshToken(token)) {
                throw new UnauthorizedException("Invalid or expired refresh token");
            }
            String email = jwtUtil.extractUsername(token);
            Auth auth = repository.findByEmail(email)
                    .orElseThrow(() -> new UnauthorizedException("User not found for refresh token"));

            String newAccessToken = jwtUtil.generateToken(auth);
            String newRefreshToken = jwtUtil.generateRefreshToken(auth);
            return mapToResponse(auth, newAccessToken, newRefreshToken);
        } catch (UnauthorizedException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new UnauthorizedException("Invalid or expired refresh token");
        }
    }

    @Override
    public UserDetails loadUserByUsername(String username) {
        Auth auth = repository.findByEmail(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + username));

        return org.springframework.security.core.userdetails.User
                .withUsername(auth.getEmail())
                .password(auth.getPassword())
                .authorities(new SimpleGrantedAuthority("ROLE_" + auth.getRole().name()))
                .build();
    }

    private AuthResponse mapToResponse(Auth auth, String token, String refreshToken) {
        return AuthResponse.builder()
                .id(auth.getId())
                .name(auth.getName())
                .email(auth.getEmail())
                .contact(auth.getContact())
                .role(auth.getRole().name())
                .token(token)
                .refreshToken(refreshToken)
                .build();
    }
}
