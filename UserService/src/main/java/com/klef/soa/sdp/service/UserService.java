package com.klef.soa.sdp.service;

import java.util.List;

import com.klef.soa.sdp.dto.UserDTO;
import com.klef.soa.sdp.entity.User;

public interface UserService {

    User createUser(UserDTO userDTO);

    List<User> getAllUsers();

    User getUserById(Long id);

    User updateUser(Long id, UserDTO userDTO);

    void deleteUser(Long id);

    User banUser(Long id);

    User unbanUser(Long id);
}