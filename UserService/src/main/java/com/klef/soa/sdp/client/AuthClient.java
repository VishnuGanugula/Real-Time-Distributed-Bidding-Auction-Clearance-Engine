package com.klef.soa.sdp.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import com.klef.soa.sdp.dto.AuthResponse;
import com.klef.soa.sdp.dto.ServiceTokenRequest;

@FeignClient(name = "auth-service", url = "${auth.service.url}")
public interface AuthClient {

    @PostMapping("/auth/service-token")
    AuthResponse issueToken(
            @RequestHeader("X-Internal-Service-Key") String serviceKey,
            @RequestBody ServiceTokenRequest request);
}
