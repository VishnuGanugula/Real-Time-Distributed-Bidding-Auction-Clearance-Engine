package com.klef.soa.sdp.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

/**
 * Stateless JWT filter that authenticates callers via Bearer JWT or validates webhook secrets
 * on payment status callbacks. Client-supplied identity headers are never trusted.
 */
@Component
@RequiredArgsConstructor
public class JwtFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;

    @Value("${payment.webhook.secret}")
    private String webhookSecret;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain)
            throws ServletException, IOException {

        if (SecurityContextHolder.getContext().getAuthentication() == null) {
            String header = request.getHeader("Authorization");

            if (header != null) {
                if (!header.startsWith("Bearer ")) {
                    response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid Authorization header");
                    return;
                }
                String token = header.substring(7).trim();
                if (jwtUtil.isTokenValid(token)) {
                    Long userId = jwtUtil.extractUserId(token);
                    String role = jwtUtil.extractRole(token);
                    if (userId != null && role != null && !role.isBlank()) {
                        setAuthentication(String.valueOf(userId), role, request);
                    } else {
                        response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Token is missing identity claims");
                        return;
                    }
                } else {
                    response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid or expired access token");
                    return;
                }
            } else {
                if (isStatusWebhookPath(request)
                        && isValidWebhookSecret(request.getHeader("X-Webhook-Secret"))) {
                    setAuthentication("webhook", "WEBHOOK", request);
                }
            }
        }

        chain.doFilter(request, response);
    }

    private void setAuthentication(String principal, String role, HttpServletRequest request) {
        String authority = role.startsWith("ROLE_") ? role : "ROLE_" + role;
        UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                principal,
                null,
                List.of(new SimpleGrantedAuthority(authority)));
        authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authToken);
    }

    private boolean isStatusWebhookPath(HttpServletRequest request) {
        String path = request.getRequestURI();
        return ("PATCH".equalsIgnoreCase(request.getMethod())
                || "PUT".equalsIgnoreCase(request.getMethod()))
                && path.matches("^/payments/[^/]+/status$");
    }

    private boolean isValidWebhookSecret(String providedSecret) {
        if (providedSecret == null || providedSecret.isBlank()
                || webhookSecret == null || webhookSecret.isBlank()) {
            return false;
        }
        return MessageDigest.isEqual(
                providedSecret.getBytes(StandardCharsets.UTF_8),
                webhookSecret.getBytes(StandardCharsets.UTF_8));
    }
}
