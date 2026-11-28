package com.klef.soa.sdp.service;

import java.util.List;

import com.klef.soa.sdp.dto.UserDTO;
import com.klef.soa.sdp.dto.UserResponseDTO;

public interface UserService {

    UserResponseDTO createUser(UserDTO userDTO);

    List<UserResponseDTO> getAllUsers();

    UserResponseDTO getUserById(Long id);

    UserResponseDTO updateUser(Long id, UserDTO userDTO);

    UserResponseDTO updateUserStatus(Long id, Boolean status);

    void deleteUser(Long id);
}
