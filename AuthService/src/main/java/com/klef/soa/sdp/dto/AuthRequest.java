package com.klef.soa.sdp.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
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
}
