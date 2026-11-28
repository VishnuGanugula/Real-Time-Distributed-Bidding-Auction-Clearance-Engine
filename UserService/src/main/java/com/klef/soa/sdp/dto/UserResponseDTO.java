package com.klef.soa.sdp.dto;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserResponseDTO {
    private Long id;
    private Long authId;
    private String fullName;
    private String email;
    private String phone;
    private String address;
    private String city;
    private Boolean status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
