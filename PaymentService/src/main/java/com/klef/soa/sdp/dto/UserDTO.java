package com.klef.soa.sdp.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserDTO 
{
	private Long id;
	private String fullName;
	private String email;
	private String phone;
	private String address;
	private String city;
	private Boolean status;
}