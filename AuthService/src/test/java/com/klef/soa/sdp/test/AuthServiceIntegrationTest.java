package com.klef.soa.sdp.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.klef.soa.sdp.configuration.AdminSeeder;
import com.klef.soa.sdp.dto.AuthRequest;
import com.klef.soa.sdp.dto.AuthResponse;
import com.klef.soa.sdp.dto.LoginRequest;
import com.klef.soa.sdp.dto.RefreshTokenRequest;
import com.klef.soa.sdp.entity.Auth;
import com.klef.soa.sdp.entity.Role;
import com.klef.soa.sdp.exception.UnauthorizedException;
import com.klef.soa.sdp.repository.AuthRepository;
import com.klef.soa.sdp.security.JwtUtil;
import com.klef.soa.sdp.service.AuthServiceimpl;

@ExtendWith(MockitoExtension.class)
class AuthServiceIntegrationTest {

    @Mock
    private AuthRepository repository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtil jwtUtil;

    @InjectMocks
    private AuthServiceimpl authService;

    @Test
    void testRegisterAlwaysAssignsUserRole() {
        AuthRequest request = authRequest("Asha", "asha@example.com");
        request.setRole(Role.ADMIN);
        Auth savedUser = auth(1L, "Asha", "asha@example.com", Role.USER);
        when(repository.findByEmail("asha@example.com")).thenReturn(Optional.empty());
        when(repository.findByContact("9876543210")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("password")).thenReturn("encoded-password");
        when(repository.save(any(Auth.class))).thenReturn(savedUser);

        AuthResponse result = authService.register(request);

        assertNotNull(result);
        assertEquals("asha@example.com", result.getEmail());
        assertEquals("USER", result.getRole());
        verify(repository).save(any(Auth.class));
    }

    @Test
    void testLoginGeneratesAccessAndRefreshTokens() {
        Auth user = auth(1L, "Asha", "asha@example.com", Role.USER);
        LoginRequest request = loginRequest("asha@example.com", "password");
        when(repository.findByEmail("asha@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password", "encoded-password")).thenReturn(true);
        when(jwtUtil.generateToken(user)).thenReturn("jwt-token");
        when(jwtUtil.generateRefreshToken(user)).thenReturn("refresh-token");

        AuthResponse result = authService.authLogin(request);

        assertEquals("jwt-token", result.getToken());
        assertEquals("refresh-token", result.getRefreshToken());
        assertEquals("USER", result.getRole());
        verify(jwtUtil).generateToken(user);
        verify(jwtUtil).generateRefreshToken(user);
    }

    @Test
    void testLoginWithInvalidPassword() {
        Auth user = auth(1L, "Asha", "asha@example.com", Role.USER);
        when(repository.findByEmail("asha@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "encoded-password")).thenReturn(false);

        assertThrows(UnauthorizedException.class,
                () -> authService.authLogin(loginRequest("asha@example.com", "wrong")));
    }

    @Test
    void testRefreshTokenIssuesNewTokens() {
        Auth user = auth(1L, "Asha", "asha@example.com", Role.USER);
        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("valid-refresh");

        when(jwtUtil.validateRefreshToken("valid-refresh")).thenReturn(true);
        when(jwtUtil.extractUsername("valid-refresh")).thenReturn("asha@example.com");
        when(repository.findByEmail("asha@example.com")).thenReturn(Optional.of(user));
        when(jwtUtil.generateToken(user)).thenReturn("new-access");
        when(jwtUtil.generateRefreshToken(user)).thenReturn("new-refresh");

        AuthResponse result = authService.refreshToken(request);

        assertEquals("new-access", result.getToken());
        assertEquals("new-refresh", result.getRefreshToken());
    }

    @Test
    void testRefreshTokenRejectsInvalidToken() {
        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("bad-token");
        when(jwtUtil.validateRefreshToken("bad-token")).thenReturn(false);

        assertThrows(UnauthorizedException.class, () -> authService.refreshToken(request));
    }

    @Test
    void testLoadUserByUsername() {
        when(repository.findByEmail("asha@example.com")).thenReturn(Optional.of(
                auth(1L, "Asha", "asha@example.com", Role.ADMIN)));

        UserDetails result = authService.loadUserByUsername("asha@example.com");

        assertEquals("asha@example.com", result.getUsername());
        assertTrue(result.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN")));
    }

    @Test
    void testJwtTokenIncludesUserIdAndRoleClaims() {
        JwtUtil tokenUtil = new JwtUtil();
        ReflectionTestUtils.setField(tokenUtil, "secret", "mysecretkeymysecretkeymysecretkeymysecretkey123");
        ReflectionTestUtils.setField(tokenUtil, "expiration", 300000L);
        ReflectionTestUtils.setField(tokenUtil, "refreshExpiration", 604800000L);

        Auth authUser = auth(7L, "Admin", "admin@example.com", Role.ADMIN);
        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername("admin@example.com")
                .password("encoded-password")
                .roles("ADMIN")
                .build();

        String accessToken = tokenUtil.generateToken(authUser);
        String refreshToken = tokenUtil.generateRefreshToken(authUser);

        assertEquals("admin@example.com", tokenUtil.extractUsername(accessToken));
        assertEquals(7L, tokenUtil.extractUserId(accessToken));
        assertEquals("ADMIN", tokenUtil.extractRole(accessToken));
        assertTrue(tokenUtil.validateToken(accessToken, userDetails));
        assertFalse(tokenUtil.validateToken(refreshToken, userDetails));
        assertTrue(tokenUtil.validateRefreshToken(refreshToken));
    }

    @Test
    void testAdminSeederCreatesAdminWhenEnvConfiguredAndAbsent() {
        AdminSeeder seeder = new AdminSeeder(repository, passwordEncoder);
        ReflectionTestUtils.setField(seeder, "adminEmail", "admin@auction.com");
        ReflectionTestUtils.setField(seeder, "adminPassword", "StrongAdminPass!");
        ReflectionTestUtils.setField(seeder, "adminName", "System Admin");
        ReflectionTestUtils.setField(seeder, "adminContact", "9999999999");

        when(repository.findByEmail("admin@auction.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("StrongAdminPass!")).thenReturn("encoded-admin-pass");

        seeder.run();

        verify(repository).save(any(Auth.class));
    }

    @Test
    void testAdminSeederSkipsWhenEnvUnset() {
        AdminSeeder seeder = new AdminSeeder(repository, passwordEncoder);
        ReflectionTestUtils.setField(seeder, "adminEmail", "");
        ReflectionTestUtils.setField(seeder, "adminPassword", "");

        seeder.run();

        verify(repository, never()).save(any(Auth.class));
    }

    private AuthRequest authRequest(String name, String email) {
        AuthRequest request = new AuthRequest();
        request.setName(name);
        request.setEmail(email);
        request.setPassword("password");
        request.setContact("9876543210");
        return request;
    }

    private LoginRequest loginRequest(String email, String password) {
        LoginRequest request = new LoginRequest();
        request.setEmail(email);
        request.setPassword(password);
        return request;
    }

    private Auth auth(long id, String name, String email, Role role) {
        return Auth.builder()
                .id(id)
                .name(name)
                .email(email)
                .password("encoded-password")
                .contact("9876543210")
                .role(role)
                .build();
    }
}
