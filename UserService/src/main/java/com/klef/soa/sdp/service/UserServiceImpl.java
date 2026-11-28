package com.klef.soa.sdp.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.klef.soa.sdp.dto.UserDTO;
import com.klef.soa.sdp.dto.UserResponseDTO;
import com.klef.soa.sdp.entity.User;
import com.klef.soa.sdp.exception.ResourceNotFoundException;
import com.klef.soa.sdp.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public UserResponseDTO createUser(UserDTO userDTO, Long authId) {
        if (authId == null) {
            throw new IllegalArgumentException("Authenticated account ID is required");
        }
        if (userRepository.findByAuthId(authId).isPresent()) {
            throw new IllegalStateException("A user profile already exists for this authenticated account");
        }
        if (userDTO.getPassword() == null || userDTO.getPassword().isBlank()) {
            throw new IllegalArgumentException("Password is required when creating a user profile");
        }
        User user = new User();
        user.setAuthId(authId);
        copyEditableFields(userDTO, user);
        user.setStatus(userDTO.getStatus() != null ? userDTO.getStatus() : Boolean.TRUE);
        return mapToResponse(userRepository.save(user));
    }

    @Override
    public List<UserResponseDTO> getAllUsers() {
        return userRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public UserResponseDTO getUserByAuthId(Long authId) {
        return mapToResponse(findUserByAuthIdOrThrow(authId));
    }

    @Override
    public UserResponseDTO updateUser(Long authId, UserDTO userDTO) {
        User existingUser = findUserByAuthIdOrThrow(authId);
        copyEditableFields(userDTO, existingUser);
        return mapToResponse(userRepository.save(existingUser));
    }

    @Override
    public UserResponseDTO updateUserStatus(Long authId, Boolean status) {
        User existingUser = findUserByAuthIdOrThrow(authId);
        existingUser.setStatus(status);
        return mapToResponse(userRepository.save(existingUser));
    }

    @Override
    public void deleteUser(Long authId) {
        User user = findUserByAuthIdOrThrow(authId);
        userRepository.deleteById(user.getId());
    }

    private User findUserByAuthIdOrThrow(Long authId) {
        return userRepository.findByAuthId(authId)
                // Existing profiles created before authId was introduced keep working when their IDs match.
                .or(() -> userRepository.findById(authId))
                .orElseThrow(() -> new ResourceNotFoundException("User profile not found for authenticated account id: " + authId));
    }

    private void copyEditableFields(UserDTO userDTO, User user) {
        user.setFullName(userDTO.getFullName());
        user.setEmail(userDTO.getEmail());
        user.setPhone(userDTO.getPhone());
        user.setAddress(userDTO.getAddress());
        user.setCity(userDTO.getCity());
        if (userDTO.getPassword() != null && !userDTO.getPassword().isBlank()) {
            user.setPasswordHash(passwordEncoder.encode(userDTO.getPassword()));
        }
    }

    private UserResponseDTO mapToResponse(User user) {
        return UserResponseDTO.builder()
                .id(user.getId())
                .authId(user.getAuthId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .address(user.getAddress())
                .city(user.getCity())
                .status(user.getStatus())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }
}
