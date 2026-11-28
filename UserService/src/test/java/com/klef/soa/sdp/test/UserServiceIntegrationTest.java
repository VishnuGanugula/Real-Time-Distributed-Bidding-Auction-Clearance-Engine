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

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.klef.soa.sdp.dto.UserDTO;
import com.klef.soa.sdp.dto.UserResponseDTO;
import com.klef.soa.sdp.entity.User;
import com.klef.soa.sdp.exception.ResourceNotFoundException;
import com.klef.soa.sdp.repository.UserRepository;
import com.klef.soa.sdp.service.UserServiceImpl;

@ExtendWith(MockitoExtension.class)
class UserServiceIntegrationTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserServiceImpl userService;

    @Test
    void testCreateUserReturnsResponseDto() {
        UserDTO userDTO = userDto("Asha", "asha@example.com");
        User savedUser = user("Asha", "asha@example.com");
        savedUser.setId(1L);
        savedUser.setAuthId(7L);
        when(userRepository.findByAuthId(7L)).thenReturn(Optional.empty());
        when(passwordEncoder.encode("StrongPass123!")).thenReturn("hashed-password");
        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        UserResponseDTO result = userService.createUser(userDTO, 7L);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("Asha", result.getFullName());
        assertEquals("asha@example.com", result.getEmail());
        assertEquals(7L, result.getAuthId());
        verify(userRepository).save(any(User.class));
    }

    @Test
    void testGetAllUsers() {
        List<User> users = List.of(user("Asha", "asha@example.com"));
        when(userRepository.findAll()).thenReturn(users);

        List<UserResponseDTO> result = userService.getAllUsers();

        assertEquals(1, result.size());
        assertEquals("asha@example.com", result.get(0).getEmail());
        verify(userRepository).findAll();
    }

    @Test
    void testGetUserByAuthId() {
        User existingUser = user("Asha", "asha@example.com");
        existingUser.setId(1L);
        existingUser.setAuthId(7L);
        when(userRepository.findByAuthId(7L)).thenReturn(Optional.of(existingUser));

        UserResponseDTO result = userService.getUserByAuthId(7L);

        assertEquals(1L, result.getId());
        assertEquals("Asha", result.getFullName());
    }

    @Test
    void testGetUserByAuthIdWhenUserDoesNotExist() {
        when(userRepository.findByAuthId(99L)).thenReturn(Optional.empty());
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class, () -> userService.getUserByAuthId(99L));

        assertTrue(exception.getMessage().contains("99"));
    }

    @Test
    void testGetUserByAuthIdSupportsMatchingLegacyProfileId() {
        User existingUser = user("Asha", "asha@example.com");
        existingUser.setId(7L);
        existingUser.setAuthId(null);
        when(userRepository.findByAuthId(7L)).thenReturn(Optional.empty());
        when(userRepository.findById(7L)).thenReturn(Optional.of(existingUser));

        UserResponseDTO result = userService.getUserByAuthId(7L);

        assertEquals(7L, result.getId());
    }

    @Test
    void testUpdateUser() {
        User existingUser = user("Old Name", "old@example.com");
        existingUser.setId(1L);
        existingUser.setAuthId(7L);
        UserDTO updateDTO = userDto("New Name", "new@example.com");
        when(userRepository.findByAuthId(7L)).thenReturn(Optional.of(existingUser));
        when(passwordEncoder.encode("StrongPass123!")).thenReturn("hashed-password");
        when(userRepository.save(existingUser)).thenReturn(existingUser);

        UserResponseDTO result = userService.updateUser(7L, updateDTO);

        assertEquals("New Name", result.getFullName());
        assertEquals("new@example.com", result.getEmail());
        verify(userRepository).save(existingUser);
    }

    @Test
    void testUpdateUserStatusSuspendsUser() {
        User existingUser = user("Asha", "asha@example.com");
        existingUser.setId(1L);
        existingUser.setAuthId(7L);
        existingUser.setStatus(true);
        when(userRepository.findByAuthId(7L)).thenReturn(Optional.of(existingUser));
        when(userRepository.save(existingUser)).thenReturn(existingUser);

        UserResponseDTO result = userService.updateUserStatus(7L, false);

        assertFalse(result.getStatus());
        verify(userRepository).save(existingUser);
    }

    @Test
    void testDeleteUser() {
        User existingUser = user("Asha", "asha@example.com");
        existingUser.setId(1L);
        existingUser.setAuthId(7L);
        when(userRepository.findByAuthId(7L)).thenReturn(Optional.of(existingUser));

        userService.deleteUser(7L);

        verify(userRepository).deleteById(1L);
    }

    @Test
    void testDeleteUserWhenUserDoesNotExist() {
        when(userRepository.findByAuthId(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> userService.deleteUser(99L));

        verify(userRepository, never()).deleteById(99L);
    }

    @Test
    void testCreateUserCopiesAllEditableFields() {
        UserDTO userDTO = UserDTO.builder()
                .fullName("Asha")
                .email("asha@example.com")
                .phone("9876543210")
                .address("Main Street")
                .city("Vijayawada")
                .password("StrongPass123!")
                .status(true)
                .build();
        when(userRepository.findByAuthId(7L)).thenReturn(Optional.empty());
        when(passwordEncoder.encode("StrongPass123!")).thenReturn("hashed-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserResponseDTO result = userService.createUser(userDTO, 7L);

        assertEquals("9876543210", result.getPhone());
        assertEquals("Main Street", result.getAddress());
        assertEquals("Vijayawada", result.getCity());
        assertEquals(true, result.getStatus());
    }

    private UserDTO userDto(String fullName, String email) {
        return UserDTO.builder()
                .fullName(fullName)
                .email(email)
                .phone("9876543210")
                .address("Main Street")
                .city("Vijayawada")
                .password("StrongPass123!")
                .status(true)
                .build();
    }

    private User user(String fullName, String email) {
        User user = new User();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPhone("9876543210");
        user.setAddress("Main Street");
        user.setCity("Vijayawada");
        user.setStatus(true);
        user.setAuthId(7L);
        return user;
    }
}
