package com.klef.soa.sdp.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.klef.soa.sdp.dto.AuthRequest;
import com.klef.soa.sdp.dto.AuthResponse;
import com.klef.soa.sdp.dto.LoginRequest;
import com.klef.soa.sdp.dto.ServiceTokenRequest;
import com.klef.soa.sdp.entity.Auth;
import com.klef.soa.sdp.entity.Role;
import com.klef.soa.sdp.exception.ResourceNotFoundException;
import com.klef.soa.sdp.exception.UnauthorizedException;
import com.klef.soa.sdp.repository.AuthRepository;
import com.klef.soa.sdp.security.JwtUtil;

@Service
public class AuthServiceimpl implements AuthService
{
	
	private final AuthRepository repository;
	private final PasswordEncoder passwordEncoder;
	private final JwtUtil jwtUtil;

	public AuthServiceimpl(AuthRepository repository, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
		this.repository = repository;
		this.passwordEncoder = passwordEncoder;
		this.jwtUtil = jwtUtil;
	}
	
	
	@Override
	public AuthResponse saveUser(AuthRequest request) 
    {
        Role userRole;

        try {
            userRole = Role.valueOf(request.getRole().trim().toUpperCase());
        } catch (Exception e) {
            throw new IllegalArgumentException("Role must be one of ADMIN, MANAGER, USER");
        }

        Auth auth = new Auth();
        auth.setName(request.getName());
        auth.setEmail(request.getEmail());
        auth.setPassword(passwordEncoder.encode(request.getPassword()));
        auth.setContact(request.getContact());
        auth.setRole(userRole);

        Auth savedauth = repository.save(auth);

        return mapToResponse(savedauth);
    }
	
	@Override
	 public List<AuthResponse> getAllUsers() 
   {
       return repository.findAll()
               .stream()
               .map(this::mapToResponse)
               .collect(Collectors.toList());
   }
	
	@Override
	public AuthResponse getUserById(Long id) 
    {

        Auth user = repository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found with id : " + id));

        return mapToResponse(user);
    }
	
	private AuthResponse mapToResponse(Auth auth) 
    {
        return mapToResponse(auth, null);
    }

	
	
	private AuthResponse mapToResponse(Auth auth, String token) 
    {
        AuthResponse response = new AuthResponse();
        response.setId(auth.getId());
        response.setName(auth.getName());
        response.setEmail(auth.getEmail());
        response.setContact(auth.getContact());
        response.setRole(auth.getRole().name());
        response.setToken(token);
        return response;
    }

	@Override
	public AuthResponse authLogin(LoginRequest request) 
	{
		Auth auth = repository.findByEmail(request.getEmail())
                .filter(foundUser -> passwordEncoder.matches(
                        request.getPassword(),
                        foundUser.getPassword()))
                .orElseThrow(() ->
                        new UnauthorizedException(
                                "Invalid Email or Password"));

        UserDetails userDetails = loadUserByUsername(auth.getEmail());
        String token = jwtUtil.generateToken(userDetails);

        return mapToResponse(auth, token);
	}

	@Override
	public AuthResponse issueServiceToken(ServiceTokenRequest request) {
		UserDetails userDetails = org.springframework.security.core.userdetails.User
				.withUsername(request.getEmail())
				.password("")
				.authorities(new SimpleGrantedAuthority("ROLE_" + request.getRole()))
				.build();
		String token = jwtUtil.generateToken(userDetails);
		AuthResponse response = new AuthResponse();
		response.setId(request.getId());
		response.setName(request.getName());
		response.setEmail(request.getEmail());
		response.setRole(request.getRole());
		response.setToken(token);
		return response;
	}

	@Override
	public UserDetails loadUserByUsername(String username) 
	{
		Auth auth = repository.findByEmail(username)
	            .orElseThrow(() ->
	                    new UsernameNotFoundException(
	                            "User not found with email: " + username));

	    return org.springframework.security.core.userdetails.User
	            .withUsername(auth.getEmail())
	            .password(auth.getPassword())
	            .authorities(new SimpleGrantedAuthority("ROLE_" + auth.getRole().name()))
	            .build();
	     
	}

	

	

}
