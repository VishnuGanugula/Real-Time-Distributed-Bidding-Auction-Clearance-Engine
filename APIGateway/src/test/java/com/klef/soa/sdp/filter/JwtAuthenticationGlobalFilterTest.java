package com.klef.soa.sdp.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ServerWebExchange;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import reactor.core.publisher.Mono;

class JwtAuthenticationGlobalFilterTest {

    private static final String SECRET = "mysecretkeymysecretkeymysecretkeymysecretkey123";
    private JwtAuthenticationGlobalFilter filter;

    @BeforeEach
    void setUp() {
        filter = new JwtAuthenticationGlobalFilter();
        ReflectionTestUtils.setField(filter, "jwtSecret", SECRET);
    }

    @Test
    void stripsSpoofedHeadersOnPublicRoute() {
        MockServerHttpRequest request = MockServerHttpRequest.post("/auth/login")
                .header("X-User-Id", "999")
                .header("X-User-Role", "ADMIN")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        CapturingChain chain = new CapturingChain();
        filter.filter(exchange, chain).block();

        assertNull(chain.captured.getRequest().getHeaders().getFirst("X-User-Id"));
        assertNull(chain.captured.getRequest().getHeaders().getFirst("X-User-Role"));
    }

    @Test
    void rejectsProtectedRouteWithoutToken() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/bids/user/1")
                .header("X-User-Id", "1")
                .header("X-User-Role", "ADMIN")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        filter.filter(exchange, new CapturingChain()).block();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    void injectsVerifiedHeadersFromJwtAndOverwritesSpoofedOnes() {
        String jwt = Jwts.builder()
                .setSubject("asha@example.com")
                .claim("userId", 42L)
                .claim("role", "USER")
                .claim("type", "access")
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + 60000))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)), SignatureAlgorithm.HS256)
                .compact();

        MockServerHttpRequest request = MockServerHttpRequest.get("/bids/user/42")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt)
                .header("X-User-Id", "1")
                .header("X-User-Role", "ADMIN")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        CapturingChain chain = new CapturingChain();
        filter.filter(exchange, chain).block();

        assertEquals("42", chain.captured.getRequest().getHeaders().getFirst("X-User-Id"));
        assertEquals("USER", chain.captured.getRequest().getHeaders().getFirst("X-User-Role"));
    }

    private static final class CapturingChain implements GatewayFilterChain {
        private ServerWebExchange captured;

        @Override
        public Mono<Void> filter(ServerWebExchange exchange) {
            this.captured = exchange;
            return Mono.empty();
        }
    }
}
