package com.klef.soa.sdp.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.klef.soa.sdp.dto.UserDTO;

// The 'name' must match exactly what the User Service registers as in Eureka
@FeignClient(name = "UserService")
public interface UserClient 
{

    @GetMapping("/users/display/{userId}")
    UserDTO getUserById(@PathVariable("userId") Long userId);
    
}