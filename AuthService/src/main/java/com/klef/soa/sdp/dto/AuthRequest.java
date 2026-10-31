package com.klef.soa.sdp.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class AuthRequest 
{
	 @NotBlank(message = "Name is required")
	 private String name;
	 
	 @Email(message = "Invalid Email")
	 @NotBlank(message = "Email is required")
	 private String email;
	 
	 @NotBlank(message = "Password is required")
	 private String password;
	 
	 @Pattern(regexp = "^[6-9]\\d{9}$",message = "Invalid Contact Number")
	 private String contact;
	 
	 @NotBlank(message = "Role is required")
	 @Pattern(regexp = "ADMIN|USER", message = "Role must be one of ADMIN,USER")
	 @Schema(
	     description = "User role",
	     allowableValues = {"ADMIN", "USER"},
	     example = "USER"
	 )
	 private String role;

	public String getName() { return name; }
	public void setName(String name) { this.name = name; }
	public String getEmail() { return email; }
	public void setEmail(String email) { this.email = email; }
	public String getPassword() { return password; }
	public void setPassword(String password) { this.password = password; }
	public String getContact() { return contact; }
	public void setContact(String contact) { this.contact = contact; }
	public String getRole() { return role; }
	public void setRole(String role) { this.role = role; }

}
