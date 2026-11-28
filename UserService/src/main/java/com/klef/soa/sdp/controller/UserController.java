package com.klef.soa.sdp.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.klef.soa.sdp.dto.UserDTO;
import com.klef.soa.sdp.dto.UserResponseDTO;
import com.klef.soa.sdp.dto.UserStatusRequest;
import com.klef.soa.sdp.service.UserService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@Validated
@RequiredArgsConstructor
@Tag(name = "Users", description = "Create accounts and manage user profiles")
@RequestMapping("/users")
public class UserController {

    private final UserService service;

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @Operation(summary = "Create user", description = "Create a profile linked to the authenticated AuthService account. Password is stored only as a BCrypt hash.")
    @PostMapping
    public ResponseEntity<UserResponseDTO> saveUser(
            Authentication authentication,
            @Valid @RequestBody UserDTO userDTO) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.createUser(userDTO, authenticatedAccountId(authentication)));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Display all users", description = "Return all user profiles. Admin access is required.")
    @GetMapping
    public ResponseEntity<List<UserResponseDTO>> getAllUsers() {
        return ResponseEntity.ok(service.getAllUsers());
    }

    @PreAuthorize("hasRole('ADMIN') or #authId.toString() == authentication.name")
    @Operation(summary = "Display user by Auth ID", description = "Return a profile linked to an AuthService account; users may view their own.")
    @GetMapping("/{authId}")
    public ResponseEntity<UserResponseDTO> getUserByAuthId(@PathVariable Long authId) {
        return ResponseEntity.ok(service.getUserByAuthId(authId));
    }

    @PreAuthorize("hasRole('ADMIN') or #authId.toString() == authentication.name")
    @Operation(summary = "Update user", description = "Update a profile by AuthService account ID; users may update their own.")
    @PutMapping("/{authId}")
    public ResponseEntity<UserResponseDTO> updateUser(
            @PathVariable Long authId,
            @Valid @RequestBody UserDTO userDTO) {
        return ResponseEntity.ok(service.updateUser(authId, userDTO));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update user status", description = "Activate or suspend a profile by AuthService account ID. Admin access is required.")
    @PatchMapping("/{authId}/status")
    public ResponseEntity<UserResponseDTO> updateUserStatus(
            @PathVariable Long authId,
            @Valid @RequestBody UserStatusRequest request) {
        return ResponseEntity.ok(service.updateUserStatus(authId, request.getStatus()));
    }

    @PreAuthorize("hasRole('ADMIN') or #authId.toString() == authentication.name")
    @Operation(summary = "Delete user", description = "Delete a profile by AuthService account ID; users may delete their own.")
    @DeleteMapping("/{authId}")
    public ResponseEntity<String> deleteUser(@PathVariable Long authId) {
        service.deleteUser(authId);
        return ResponseEntity.ok("User deleted successfully");
    }

    private Long authenticatedAccountId(Authentication authentication) {
        return Long.valueOf(authentication.getName());
    }
}
