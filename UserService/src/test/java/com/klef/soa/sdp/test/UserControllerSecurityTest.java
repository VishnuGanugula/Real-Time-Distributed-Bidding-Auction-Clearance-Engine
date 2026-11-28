package com.klef.soa.sdp.test;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import com.klef.soa.sdp.configuration.SecurityConfig;
import com.klef.soa.sdp.controller.UserController;
import com.klef.soa.sdp.dto.UserResponseDTO;
import com.klef.soa.sdp.security.GatewayAuthFilter;
import com.klef.soa.sdp.service.UserService;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;

@WebMvcTest(UserController.class)
@Import({SecurityConfig.class, GatewayAuthFilter.class})
@TestPropertySource(properties = "jwt.secret=test-jwt-secret-which-is-long-enough-123456")
class UserControllerSecurityTest {

    private static final String JWT_SECRET = "test-jwt-secret-which-is-long-enough-123456";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;

    @Test
    void clientSuppliedIdentityHeadersDoNotAuthenticateARequest() throws Exception {
        mockMvc.perform(get("/users")
                        .header("X-User-Id", "1")
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getAllUsersRequiresAdmin() throws Exception {
        mockMvc.perform(get("/users")
                        .header("Authorization", bearerToken(1L, "USER")))
                .andExpect(status().isForbidden());

        when(userService.getAllUsers()).thenReturn(List.of());
        mockMvc.perform(get("/users")
                        .header("Authorization", bearerToken(1L, "ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void getUserByAuthIdAllowsOwnerOrAdminAndRejectsOtherUser() throws Exception {
        UserResponseDTO dto = UserResponseDTO.builder().id(1L).authId(5L).fullName("Asha").email("a@b.com").status(true).build();
        when(userService.getUserByAuthId(5L)).thenReturn(dto);

        mockMvc.perform(get("/users/5")
                        .header("Authorization", bearerToken(5L, "USER")))
                .andExpect(status().isOk());

        mockMvc.perform(get("/users/5")
                        .header("Authorization", bearerToken(6L, "USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void patchUserStatusRequiresAdmin() throws Exception {
        UserResponseDTO dto = UserResponseDTO.builder().id(5L).status(false).build();
        when(userService.updateUserStatus(eq(5L), eq(false))).thenReturn(dto);

        mockMvc.perform(patch("/users/5/status")
                        .header("Authorization", bearerToken(5L, "USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":false}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/users/5/status")
                        .header("Authorization", bearerToken(1L, "ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":false}"))
                .andExpect(status().isOk());
    }

    @Test
    void createUserValidatesRequestBody() throws Exception {
        mockMvc.perform(post("/users")
                        .header("Authorization", bearerToken(1L, "USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"\",\"email\":\"invalid\"}"))
                .andExpect(status().isBadRequest());

        when(userService.createUser(any(), eq(1L))).thenReturn(UserResponseDTO.builder().id(1L).authId(1L).build());
        mockMvc.perform(post("/users")
                        .header("Authorization", bearerToken(1L, "USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Asha\",\"email\":\"asha@example.com\",\"password\":\"StrongPass123!\"}"))
                .andExpect(status().isCreated());
    }

    private String bearerToken(Long userId, String role) {
        SecretKey key = Keys.hmacShaKeyFor(JWT_SECRET.getBytes(StandardCharsets.UTF_8));
        String token = Jwts.builder()
                .setSubject("user" + userId + "@example.com")
                .claim("userId", userId)
                .claim("role", role)
                .claim("type", "access")
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
        return "Bearer " + token;
    }
}
