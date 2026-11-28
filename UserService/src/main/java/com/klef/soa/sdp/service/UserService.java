package com.klef.soa.sdp.service;

import java.util.List;

import com.klef.soa.sdp.dto.UserDTO;
import com.klef.soa.sdp.dto.UserResponseDTO;

public interface UserService {

    UserResponseDTO createUser(UserDTO userDTO, Long authId);

    List<UserResponseDTO> getAllUsers();

    UserResponseDTO getUserByAuthId(Long authId);

    UserResponseDTO updateUser(Long authId, UserDTO userDTO);

    UserResponseDTO updateUserStatus(Long authId, Boolean status);

    void deleteUser(Long authId);
}
