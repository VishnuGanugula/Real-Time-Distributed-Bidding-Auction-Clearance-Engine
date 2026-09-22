package com.klef.soa.sdp.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;

import com.klef.soa.sdp.dto.UserDTO;
import com.klef.soa.sdp.entity.User;
import com.klef.soa.sdp.exception.ResourceNotFoundException;
import com.klef.soa.sdp.repository.UserRepository;
import com.klef.soa.sdp.service.UserService;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;

    public UserServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public User createUser(UserDTO userDTO) {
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
        user.setPhone(userDTO.getPhone());
        user.setAddress(userDTO.getAddress());
        user.setCity(userDTO.getCity());
        user.setStatus(userDTO.getStatus());
    }

    @Override
    public void deleteUser(Long id) {
        getUserById(id);
        userRepository.deleteById(id);
    }

    @Override
    public User banUser(Long id) {
        User user = getUserById(id);
        user.setStatus(false);
        return userRepository.save(user);
    }

    @Override
    public User unbanUser(Long id) {
        User user = getUserById(id);
        user.setStatus(true);
        return userRepository.save(user);
    }
}