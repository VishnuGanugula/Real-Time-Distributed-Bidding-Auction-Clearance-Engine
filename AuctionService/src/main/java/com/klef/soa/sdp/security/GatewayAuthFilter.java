package com.klef.soa.sdp.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.security.MessageDigest;
import java.util.Date;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Authenticates direct service calls with the same signed access token as the API gateway. */
@Component
public class GatewayAuthFilter extends OncePerRequestFilter {

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Value("${internal.service.secret:}")
    private String internalServiceSecret;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String authorization = request.getHeader("Authorization");
        if (authorization != null) {
            if (!authorization.startsWith("Bearer ")) {
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid Authorization header");
                return;
            }
            try {
                Claims claims = parseAccessToken(authorization.substring(7).trim());
                Number userId = claims.get("userId", Number.class);
                String role = claims.get("role", String.class);
                if (userId == null || role == null || role.isBlank()) {
                    response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Token is missing identity claims");
                    return;
                }
                setAuthentication(String.valueOf(userId.longValue()), role, request);
            } catch (Exception ex) {
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid or expired access token");
                return;
            }
        } else if (isValidInternalSecret(request.getHeader("X-Internal-Secret"))) {
            setAuthentication("internal-service", "INTERNAL", request);
        }

        filterChain.doFilter(request, response);
    }

    private Claims parseAccessToken(String token) {
        Claims claims = Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .setAllowedClockSkewSeconds(30)
                .build()
                .parseClaimsJws(token)
                .getBody();
        Date expiration = claims.getExpiration();
        if (!"access".equalsIgnoreCase(claims.get("type", String.class))
                || expiration == null || expiration.before(new Date())) {
            throw new IllegalArgumentException("Token is not a valid access token");
        }
        return claims;
    }

    private void setAuthentication(String principal, String role, HttpServletRequest request) {
        String normalizedRole = role.startsWith("ROLE_") ? role : "ROLE_" + role;
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                principal,
                null,
                List.of(new SimpleGrantedAuthority(normalizedRole)));
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authentication);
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

    private Key getSigningKey() {
        return Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
    }
}
