package com.klef.soa.sdp.client;

import com.klef.soa.sdp.dto.UserDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "UserService")
public interface UserClient {

    @GetMapping("/users/display/{userId}")
    UserDTO getUserById(@PathVariable("userId") Long userId);
}