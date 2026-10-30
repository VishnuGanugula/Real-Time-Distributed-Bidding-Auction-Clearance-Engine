package com.klef.soa.sdp.service;

import com.klef.soa.sdp.dto.AuthRequest;
import com.klef.soa.sdp.dto.AuthResponse;
import com.klef.soa.sdp.dto.LoginRequest;
import com.klef.soa.sdp.dto.ServiceTokenRequest;

import java.util.List;

import org.springframework.security.core.userdetails.UserDetails;

public interface AuthService 
{
	AuthResponse saveUser(AuthRequest request);
	
	List<AuthResponse> getAllUsers();
	
	AuthResponse getUserById(Long id);
	
	AuthResponse authLogin(LoginRequest request);

	AuthResponse issueServiceToken(ServiceTokenRequest request);
	
	UserDetails loadUserByUsername(String username);
}
