package com.klef.soa.sdp.test;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.klef.soa.sdp.configuration.SecurityConfig;
import com.klef.soa.sdp.controller.UserController;
import com.klef.soa.sdp.dto.UserResponseDTO;
import com.klef.soa.sdp.security.GatewayAuthFilter;
import com.klef.soa.sdp.service.UserService;

@WebMvcTest(UserController.class)
@Import({SecurityConfig.class, GatewayAuthFilter.class})
class UserControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;

    @Test
    void getAllUsersRequiresAdmin() throws Exception {
        mockMvc.perform(get("/users")
                        .header("X-User-Id", "1")
                        .header("X-User-Role", "USER"))
                .andExpect(status().isForbidden());

        when(userService.getAllUsers()).thenReturn(List.of());
        mockMvc.perform(get("/users")
                        .header("X-User-Id", "1")
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk());
    }

    @Test
    void getUserByIdAllowsOwnerOrAdminAndRejectsOtherUser() throws Exception {
        UserResponseDTO dto = UserResponseDTO.builder().id(5L).fullName("Asha").email("a@b.com").status(true).build();
        when(userService.getUserById(5L)).thenReturn(dto);

        mockMvc.perform(get("/users/5")
                        .header("X-User-Id", "5")
                        .header("X-User-Role", "USER"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/users/5")
                        .header("X-User-Id", "6")
                        .header("X-User-Role", "USER"))
                .andExpect(status().isForbidden());
    }

    @Test
    void patchUserStatusRequiresAdmin() throws Exception {
        UserResponseDTO dto = UserResponseDTO.builder().id(5L).status(false).build();
        when(userService.updateUserStatus(eq(5L), eq(false))).thenReturn(dto);

        mockMvc.perform(patch("/users/5/status")
                        .header("X-User-Id", "5")
                        .header("X-User-Role", "USER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":false}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/users/5/status")
                        .header("X-User-Id", "1")
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":false}"))
                .andExpect(status().isOk());
    }

    @Test
    void createUserValidatesRequestBody() throws Exception {
        mockMvc.perform(post("/users")
                        .header("X-User-Id", "1")
                        .header("X-User-Role", "USER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"\",\"email\":\"invalid\"}"))
                .andExpect(status().isBadRequest());

        when(userService.createUser(any())).thenReturn(UserResponseDTO.builder().id(1L).build());
        mockMvc.perform(post("/users")
                        .header("X-User-Id", "1")
                        .header("X-User-Role", "USER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Asha\",\"email\":\"asha@example.com\"}"))
                .andExpect(status().isCreated());
    }
}
