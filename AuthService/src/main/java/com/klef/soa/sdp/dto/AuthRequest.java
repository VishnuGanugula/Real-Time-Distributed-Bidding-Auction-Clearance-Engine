package com.klef.soa.sdp.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import com.klef.soa.sdp.entity.Role;

import io.swagger.v3.oas.annotations.media.Schema;

@Data
public class AuthRequest {

    @NotBlank(message = "Name is required")
    private String name;

    @Email(message = "Invalid Email")
    @NotBlank(message = "Email is required")
    private String email;

    @NotBlank(message = "Password is required")
    private String password;

    @NotBlank(message = "Contact number is required")
    @Pattern(regexp = "^[6-9]\\d{9}$", message = "Invalid Contact Number")
    private String contact;

    @Schema(description = "Account role type. Public registration always creates a USER account; ADMIN accounts are provisioned securely.",
            example = "USER", allowableValues = {"USER", "ADMIN"})
    private Role role;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getContact() { return contact; }
    public void setContact(String contact) { this.contact = contact; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
}
