package com.klef.soa.sdp.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.klef.soa.sdp.dto.AuthRequest;
import com.klef.soa.sdp.dto.AuthResponse;
import com.klef.soa.sdp.dto.LoginRequest;
import com.klef.soa.sdp.dto.ServiceTokenRequest;
import com.klef.soa.sdp.service.AuthService;

import jakarta.validation.Valid;

@RestController
@Validated
@RequestMapping("/auth")
public class AuthController 
{
	@Autowired
	private AuthService service;

	@Value("${auth.internal-service-key}")
	private String internalServiceKey;
	
	@GetMapping("/")
	public String home()
	{
		return "Auth Service Project";
	}
	
	@PostMapping("/add")
    public ResponseEntity<AuthResponse> saveUser(@Valid @RequestBody AuthRequest request) 
    {
        return new ResponseEntity<>(service.saveUser(request), HttpStatus.CREATED);
    }
	
	@PreAuthorize("hasRole('ADMIN')")
    @GetMapping("displayall")
    public ResponseEntity<List<AuthResponse>> getAllUsers() 
    {
        return ResponseEntity.ok(service.getAllUsers());
    }
	
	@PreAuthorize("hasAnyRole('ADMIN','USER','MANAGER')")
    @GetMapping("display/{id}")
    public ResponseEntity<AuthResponse> getUserById(@PathVariable Long id) 
    {
        return ResponseEntity.ok(service.getUserById(id));
    }
	
	@PostMapping("/login")
    public ResponseEntity<AuthResponse> authlogin(@Valid @RequestBody LoginRequest request)
    {
 	   AuthResponse response = service.authLogin(request);
 	
 	   return ResponseEntity.ok(response); // 200
    }

    @PostMapping("/service-token")
    public ResponseEntity<AuthResponse> issueServiceToken(
            @RequestHeader("X-Internal-Service-Key") String serviceKey,
            @RequestBody ServiceTokenRequest request) {
        if (!internalServiceKey.equals(serviceKey)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(service.issueServiceToken(request));
    }
	
}
