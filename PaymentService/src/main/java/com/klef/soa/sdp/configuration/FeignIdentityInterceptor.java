package com.klef.soa.sdp.configuration;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import jakarta.servlet.http.HttpServletRequest;

/**
 * Propagates verified identity headers on outgoing Feign calls from incoming headers
 * or from the authenticated SecurityContext.
 */
@Component
public class FeignIdentityInterceptor implements RequestInterceptor {

    @Override
    public void apply(RequestTemplate template) {
        String userId = null;
        String userRole = null;

        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            HttpServletRequest request = attrs.getRequest();
            userId = request.getHeader("X-User-Id");
            userRole = request.getHeader("X-User-Role");
        }

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if ((userId == null || userId.isBlank()) && auth != null && auth.isAuthenticated()) {
            userId = auth.getName();
        }
        if ((userRole == null || userRole.isBlank()) && auth != null && auth.isAuthenticated()) {
            userRole = auth.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .findFirst()
                    .orElse(null);
        }

        if (userId != null && !userId.isBlank()) {
            template.header("X-User-Id", userId);
        }
        if (userRole != null && !userRole.isBlank()) {
            template.header("X-User-Role", userRole);
        }
    }
}
