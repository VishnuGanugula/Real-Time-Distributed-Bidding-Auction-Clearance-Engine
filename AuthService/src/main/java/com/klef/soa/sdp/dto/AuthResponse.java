package com.klef.soa.sdp.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AuthResponse {

    public AuthResponse() {
    }

    private Long id;
    private String name;
    private String email;
    private String contact;
    private String role;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String token;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String refreshToken;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getContact() { return contact; }
    public void setContact(String contact) { this.contact = contact; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
    public String getRefreshToken() { return refreshToken; }
    public void setRefreshToken(String refreshToken) { this.refreshToken = refreshToken; }

    public static AuthResponseBuilder builder() { return new AuthResponseBuilder(); }

    public static class AuthResponseBuilder {
        private final AuthResponse response = new AuthResponse();
        public AuthResponseBuilder id(Long id) { response.id = id; return this; }
        public AuthResponseBuilder name(String name) { response.name = name; return this; }
        public AuthResponseBuilder email(String email) { response.email = email; return this; }
        public AuthResponseBuilder contact(String contact) { response.contact = contact; return this; }
        public AuthResponseBuilder role(String role) { response.role = role; return this; }
        public AuthResponseBuilder token(String token) { response.token = token; return this; }
        public AuthResponseBuilder refreshToken(String refreshToken) { response.refreshToken = refreshToken; return this; }
        public AuthResponse build() { return response; }
    }
}
