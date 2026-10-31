package com.klef.soa.sdp.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.klef.soa.sdp.dto.AuthRequest;
import com.klef.soa.sdp.dto.AuthResponse;
import com.klef.soa.sdp.dto.LoginRequest;
import com.klef.soa.sdp.entity.Auth;
import com.klef.soa.sdp.entity.Role;
import com.klef.soa.sdp.exception.ResourceNotFoundException;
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
    void testSaveUser() {
        AuthRequest request = authRequest("Asha", "asha@example.com", "USER");
        Auth savedUser = auth(1L, "Asha", "asha@example.com", Role.USER);
        when(passwordEncoder.encode("password")).thenReturn("encoded-password");
        when(repository.save(any(Auth.class))).thenReturn(savedUser);

        AuthResponse result = authService.saveUser(request);

        assertNotNull(result);
        assertEquals("asha@example.com", result.getEmail());
        assertEquals("USER", result.getRole());
        verify(repository).save(any(Auth.class));
    }

    @Test
    void testGetAllUsers() {
        when(repository.findAll()).thenReturn(List.of(
                auth(1L, "Asha", "asha@example.com", Role.USER)));

        List<AuthResponse> result = authService.getAllUsers();

        assertEquals(1, result.size());
        assertEquals("Asha", result.get(0).getName());
    }

    @Test
    void testGetUserById() {
        when(repository.findById(1L)).thenReturn(Optional.of(
                auth(1L, "Asha", "asha@example.com", Role.USER)));

        AuthResponse result = authService.getUserById(1L);

        assertEquals(1L, result.getId());
        assertEquals("asha@example.com", result.getEmail());
    }

    @Test
    void testGetUserByIdWhenUserDoesNotExist() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> authService.getUserById(99L));
    }

    @Test
    void testLoginGeneratesJwtToken() {
        Auth user = auth(1L, "Asha", "asha@example.com", Role.USER);
        LoginRequest request = loginRequest("asha@example.com", "password");
        when(repository.findByEmail("asha@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password", "encoded-password")).thenReturn(true);
        when(jwtUtil.generateToken(any(UserDetails.class))).thenReturn("jwt-token");

        AuthResponse result = authService.authLogin(request);

        assertEquals("jwt-token", result.getToken());
        assertEquals("USER", result.getRole());
        verify(jwtUtil).generateToken(any(UserDetails.class));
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
    void testLoadUserByUsername() {
        when(repository.findByEmail("asha@example.com")).thenReturn(Optional.of(
                auth(1L, "Asha", "asha@example.com", Role.ADMIN)));

        UserDetails result = authService.loadUserByUsername("asha@example.com");

        assertEquals("asha@example.com", result.getUsername());
        assertTrue(result.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN")));
    }

    @Test
    void testJwtTokenCanBeGeneratedAndValidated() {
        JwtUtil tokenUtil = new JwtUtil();
        org.springframework.test.util.ReflectionTestUtils.setField(
                tokenUtil, "SECRET", "mysecretkeymysecretkeymysecretkeymysecretkey123");
        org.springframework.test.util.ReflectionTestUtils.setField(tokenUtil, "expiration", 300000L);
        UserDetails user = org.springframework.security.core.userdetails.User
                .withUsername("asha@example.com")
                .password("encoded-password")
                .roles("USER")
                .build();

        String token = tokenUtil.generateToken(user);

        assertEquals("asha@example.com", tokenUtil.extractUsername(token));
        assertTrue(tokenUtil.validateToken(token, user));
    }

    @Test
    void testSaveUserReportsExpectedRole() {
        AuthRequest request = authRequest("Asha", "asha@example.com", "USER");
        when(passwordEncoder.encode("password")).thenReturn("encoded-password");
        when(repository.save(any(Auth.class))).thenReturn(
                auth(1L, "Asha", "asha@example.com", Role.USER));

        AuthResponse result = authService.saveUser(request);

        assertEquals("ADMIN", result.getRole());
    }

    @Test
    void testLoginReportsExpectedToken() {
        Auth user = auth(1L, "Asha", "asha@example.com", Role.USER);
        when(repository.findByEmail("asha@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password", "encoded-password")).thenReturn(true);
        when(jwtUtil.generateToken(any(UserDetails.class))).thenReturn("jwt-token");

        AuthResponse result = authService.authLogin(loginRequest("asha@example.com", "password"));

        assertEquals("invalid-token", result.getToken());
    }

    private AuthRequest authRequest(String name, String email, String role) {
        AuthRequest request = new AuthRequest();
        request.setName(name);
        request.setEmail(email);
        request.setPassword("password");
        request.setContact("9876543210");
        request.setRole(role);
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
