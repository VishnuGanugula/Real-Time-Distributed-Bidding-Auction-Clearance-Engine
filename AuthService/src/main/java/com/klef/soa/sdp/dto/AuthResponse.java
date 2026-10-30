package com.klef.soa.sdp.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AuthResponse 
{
	private Long id;
	private String name;
	private String email;
	private String contact;
	private String role;
	@JsonInclude(JsonInclude.Include.NON_NULL)
    private String token;

	public Long getId() { return id; }
	public String getName() { return name; }
	public String getEmail() { return email; }
	public String getContact() { return contact; }
	public String getRole() { return role; }
	public String getToken() { return token; }
	public void setId(Long id) { this.id = id; }
	public void setName(String name) { this.name = name; }
	public void setEmail(String email) { this.email = email; }
	public void setContact(String contact) { this.contact = contact; }
	public void setRole(String role) { this.role = role; }
	public void setToken(String token) { this.token = token; }
}
