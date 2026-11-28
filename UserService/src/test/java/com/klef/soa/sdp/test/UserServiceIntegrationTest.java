package com.klef.soa.sdp.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.klef.soa.sdp.dto.UserDTO;
import com.klef.soa.sdp.entity.User;
import com.klef.soa.sdp.exception.ResourceNotFoundException;
import com.klef.soa.sdp.repository.UserRepository;
import com.klef.soa.sdp.service.UserServiceImpl;

@ExtendWith(MockitoExtension.class)
class UserServiceIntegrationTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserServiceImpl userService;

    @Test
    void testCreateUser() {
        UserDTO userDTO = userDto("Asha", "asha@example.com");
        User savedUser = user("Asha", "asha@example.com");
        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        User result = userService.createUser(userDTO);

        assertNotNull(result);
        assertEquals("Asha", result.getFullName());
        assertEquals("asha@example.com", result.getEmail());
        verify(userRepository).save(any(User.class));
    }

    @Test
    void testGetAllUsers() {
        List<User> users = List.of(user("Asha", "asha@example.com"));
        when(userRepository.findAll()).thenReturn(users);

        List<User> result = userService.getAllUsers();

        assertEquals(1, result.size());
        assertEquals("asha@example.com", result.get(0).getEmail());
        verify(userRepository).findAll();
    }

    @Test
    void testGetUserById() {
        User existingUser = user("Asha", "asha@example.com");
        existingUser.setId(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(existingUser));

        User result = userService.getUserById(1L);

        assertEquals(1L, result.getId());
        assertEquals("Asha", result.getFullName());
    }

    @Test
    void testGetUserByIdWhenUserDoesNotExist() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class, () -> userService.getUserById(99L));

        assertTrue(exception.getMessage().contains("99"));
    }

    @Test
    void testUpdateUser() {
        User existingUser = user("Old Name", "old@example.com");
        existingUser.setId(1L);
        UserDTO updateDTO = userDto("New Name", "new@example.com");
        when(userRepository.findById(1L)).thenReturn(Optional.of(existingUser));
        when(userRepository.save(existingUser)).thenReturn(existingUser);

        User result = userService.updateUser(1L, updateDTO);

        assertEquals("New Name", result.getFullName());
        assertEquals("new@example.com", result.getEmail());
        verify(userRepository).save(existingUser);
    }

    @Test
    void testDeleteUser() {
        User existingUser = user("Asha", "asha@example.com");
        existingUser.setId(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(existingUser));

        userService.deleteUser(1L);

        verify(userRepository).deleteById(1L);
    }

    @Test
    void testDeleteUserWhenUserDoesNotExist() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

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
                .status(true)
                .build();
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User result = userService.createUser(userDTO);

        assertEquals("9876543210", result.getPhone());
        assertEquals("Main Street", result.getAddress());
        assertEquals("Vijayawada", result.getCity());
        assertEquals(true, result.getStatus());
    }

    @Test
    @Disabled("Complex validation case is intentionally left for a later enhancement")
    void testCreateUserWithDuplicateEmail() {
        // Duplicate-email validation is not implemented by the current service.
    }

    @Test
    @Disabled("Complex validation case is intentionally left for a later enhancement")
    void testCreateUserWithMissingRequiredFields() {
        // Required-field validation is currently delegated to the database schema.
    }

    private UserDTO userDto(String fullName, String email) {
        return UserDTO.builder()
                .fullName(fullName)
                .email(email)
                .phone("9876543210")
                .address("Main Street")
                .city("Vijayawada")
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
        return user;
    }
}
