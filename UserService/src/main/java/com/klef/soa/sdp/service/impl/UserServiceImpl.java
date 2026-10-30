package com.klef.soa.sdp.service.impl;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.klef.soa.sdp.client.AuthClient;
import com.klef.soa.sdp.dto.AuthResponse;
import com.klef.soa.sdp.dto.LoginRequest;
import com.klef.soa.sdp.dto.ServiceTokenRequest;
import com.klef.soa.sdp.dto.UserDTO;
import com.klef.soa.sdp.entity.User;
import com.klef.soa.sdp.exception.DuplicateResourceException;
import com.klef.soa.sdp.exception.ResourceNotFoundException;
import com.klef.soa.sdp.exception.UnauthorizedException;
import com.klef.soa.sdp.repository.UserRepository;
import com.klef.soa.sdp.service.UserService;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthClient authClient;
    private final String internalServiceKey;

    public UserServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder,
            AuthClient authClient,
            @Value("${auth.internal-service-key}") String internalServiceKey) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authClient = authClient;
        this.internalServiceKey = internalServiceKey;
    }

    @Override
    public User createUser(UserDTO userDTO) {
        if (userRepository.existsByEmail(userDTO.getEmail())) {
            throw new DuplicateResourceException(
                    "User already exists with email: " + userDTO.getEmail());
        }

        User user = new User();
        copyEditableFields(userDTO, user);
        return userRepository.save(user);
    }

    @Override
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    @Override
    public User getUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    @Override
    public User updateUser(Long id, UserDTO userDTO) {
        User existingUser = getUserById(id);

        copyEditableFields(userDTO, existingUser);

        return userRepository.save(existingUser);
    }

    private void copyEditableFields(UserDTO userDTO, User user) {
        user.setFullName(userDTO.getFullName());
        user.setEmail(userDTO.getEmail());
        if (userDTO.getPassword() != null && !userDTO.getPassword().isBlank()) {
            user.setPassword(passwordEncoder.encode(userDTO.getPassword()));
        }
        user.setAddress(userDTO.getAddress());
        user.setStatus(userDTO.getStatus());
    }

    @Override
    public void deleteUser(Long id) {
        getUserById(id);
        userRepository.deleteById(id);
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .filter(foundUser -> Boolean.TRUE.equals(foundUser.getStatus()))
                .filter(foundUser -> passwordEncoder.matches(
                        request.getPassword(), foundUser.getPassword()))
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

        AuthResponse response = new AuthResponse();
        response.setId(user.getId());
        response.setName(user.getFullName());
        response.setEmail(user.getEmail());
        response.setMessage("Login successful");
        AuthResponse tokenResponse = authClient.issueToken(
                internalServiceKey,
                new ServiceTokenRequest(user.getId(), user.getFullName(), user.getEmail(), "USER"));
        response.setToken(tokenResponse.getToken());
        return response;
    }
}