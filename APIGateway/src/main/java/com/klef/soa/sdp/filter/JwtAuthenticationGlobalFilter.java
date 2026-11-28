package com.klef.soa.sdp.filter;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import reactor.core.publisher.Mono;

/**
 * Global Gateway filter that strips spoofable identity headers, validates JWTs on protected
 * routes, and injects verified X-User-Id and X-User-Role headers downstream.
 */
@Component
public class JwtAuthenticationGlobalFilter implements GlobalFilter, Ordered {

    public static final String HEADER_USER_ID = "X-User-Id";
    public static final String HEADER_USER_ROLE = "X-User-Role";

    private static final List<String> PUBLIC_PATHS = List.of(
            "/auth/login",
            "/auth/register",
            "/auth/refresh",
            "/swagger-ui",
            "/v3/api-docs",
            "/webjars"
    );

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest originalRequest = exchange.getRequest();
        String path = originalRequest.getURI().getPath();
        HttpMethod method = originalRequest.getMethod();

        // Always strip client-supplied identity and internal headers to prevent spoofing.
        ServerHttpRequest sanitizedRequest = originalRequest.mutate()
                .headers(headers -> {
                    headers.remove(HEADER_USER_ID);
                    headers.remove(HEADER_USER_ROLE);
                    headers.remove("X-Internal-Secret");
                })
                .build();

        String authHeader = originalRequest.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        boolean hasBearerToken = authHeader != null && authHeader.startsWith("Bearer ");

        if (isPublicEndpoint(path, method) && !hasBearerToken) {
            return chain.filter(exchange.mutate().request(sanitizedRequest).build());
        }

        if (!hasBearerToken) {
            return unauthorizedResponse(exchange.getResponse(), "Missing or invalid Authorization header");
        }

        String token = authHeader.substring(7).trim();
        try {
            Claims claims = parseAndValidateClaims(token);
            String tokenType = claims.get("type", String.class);
            if (!"access".equalsIgnoreCase(tokenType)) {
                return unauthorizedResponse(exchange.getResponse(), "An access token is required for API access");
            }

            Object userIdObj = claims.get("userId");
            String role = claims.get("role", String.class);
            if (userIdObj == null || role == null || role.isBlank()) {
                return unauthorizedResponse(exchange.getResponse(), "Token missing required identity claims");
            }

            String normalizedRole = role.startsWith("ROLE_") ? role.substring(5) : role;

            ServerHttpRequest authenticatedRequest = sanitizedRequest.mutate()
                    .header(HEADER_USER_ID, String.valueOf(userIdObj))
                    .header(HEADER_USER_ROLE, normalizedRole)
                    .build();

            return chain.filter(exchange.mutate().request(authenticatedRequest).build());
        } catch (Exception ex) {
            return unauthorizedResponse(exchange.getResponse(), "Invalid or expired JWT token");
        }
    }

    @Override
    public int getOrder() {
        return -1;
    }

    private boolean isPublicEndpoint(String path, HttpMethod method) {
        if (PUBLIC_PATHS.stream().anyMatch(path::startsWith) || path.endsWith("/v3/api-docs")) {
            return true;
        }
        if (HttpMethod.GET.equals(method) && (path.equals("/auctions") || path.startsWith("/auctions/"))) {
            return true;
        }
        // Payment gateway webhooks authenticate via X-Webhook-Secret in PaymentService.
        return (HttpMethod.PATCH.equals(method) || HttpMethod.PUT.equals(method))
                && path.matches("^/payments/[^/]+/status$");
    }

    private Claims parseAndValidateClaims(String token) {
        Claims claims = Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .setAllowedClockSkewSeconds(30)
                .build()
                .parseClaimsJws(token)
                .getBody();

        Date expiration = claims.getExpiration();
        if (expiration == null || expiration.before(new Date())) {
            throw new IllegalArgumentException("Token expired");
        }
        return claims;
    }

    private Key getSigningKey() {
        return Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
    }

    private Mono<Void> unauthorizedResponse(ServerHttpResponse response, String message) {
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"error\":\"Unauthorized\",\"message\":\"" + message + "\"}";
        DataBuffer buffer = response.bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }
}
