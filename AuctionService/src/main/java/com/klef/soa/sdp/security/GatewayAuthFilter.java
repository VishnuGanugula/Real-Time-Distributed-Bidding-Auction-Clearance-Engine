package com.klef.soa.sdp.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Populates Spring SecurityContext from verified identity headers injected by the API Gateway,
 * or from an internal service secret for trusted service-to-service callbacks.
 */
@Component
public class GatewayAuthFilter extends OncePerRequestFilter {

    @Value("${internal.service.secret:}")
    private String internalServiceSecret;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String userId = request.getHeader("X-User-Id");
        String userRole = request.getHeader("X-User-Role");
        String providedInternalSecret = request.getHeader("X-Internal-Secret");

        if (isValidInternalSecret(providedInternalSecret)) {
            UsernamePasswordAuthenticationToken internalAuth =
                    new UsernamePasswordAuthenticationToken(
                            "internal-service",
                            null,
                            List.of(new SimpleGrantedAuthority("ROLE_INTERNAL")));
            SecurityContextHolder.getContext().setAuthentication(internalAuth);
        } else if (userId != null && !userId.isBlank() && userRole != null && !userRole.isBlank()) {
            String normalizedRole = userRole.startsWith("ROLE_") ? userRole : "ROLE_" + userRole;
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                            userId.trim(),
                            null,
                            List.of(new SimpleGrantedAuthority(normalizedRole.trim())));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        }

        filterChain.doFilter(request, response);
    }

    private boolean isValidInternalSecret(String providedSecret) {
        if (providedSecret == null || providedSecret.isBlank()
                || internalServiceSecret == null || internalServiceSecret.isBlank()) {
            return false;
        }
        return MessageDigest.isEqual(
                providedSecret.getBytes(StandardCharsets.UTF_8),
                internalServiceSecret.getBytes(StandardCharsets.UTF_8));
    }
}
