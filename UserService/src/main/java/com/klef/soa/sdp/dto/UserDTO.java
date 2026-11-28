package com.klef.soa.sdp.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserDTO {

    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "User profile record ID")
    private Long id;

    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Authenticated AuthService account ID linked to this profile")
    private Long authId;

    @NotBlank(message = "Full name is required")
    @Size(max = 100, message = "Full name must be at most 100 characters")
    private String fullName;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    @Size(max = 150, message = "Email must be at most 150 characters")
    private String email;

    @Size(max = 20, message = "Phone number must be at most 20 characters")
    private String phone;

    @Size(max = 255, message = "Address must be at most 255 characters")
    private String address;

    @Size(max = 100, message = "City must be at most 100 characters")
    private String city;

    @Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Schema(description = "Password for the user profile. It is stored only as a BCrypt hash and is never returned.",
            accessMode = Schema.AccessMode.WRITE_ONLY, example = "StrongPass123!")
    private String password;

    private Boolean status;
}
