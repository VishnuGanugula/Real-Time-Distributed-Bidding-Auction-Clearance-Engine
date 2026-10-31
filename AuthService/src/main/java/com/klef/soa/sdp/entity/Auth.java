package com.klef.soa.sdp.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "auth")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Auth 
{
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private long id;
	
	@Column(nullable =  false)
	private String name;
	@Column(nullable = false, unique = true)
	private String email;
	@Column(nullable = false)
	private String password;
	@Column(nullable = false, unique = true)
	private String contact;
	
	@Enumerated(EnumType.STRING)
    @Column(nullable = false)
	private Role role;

	public long getId() { return id; }
	public void setId(long id) { this.id = id; }
	public String getName() { return name; }
	public void setName(String name) { this.name = name; }
	public String getEmail() { return email; }
	public void setEmail(String email) { this.email = email; }
	public String getPassword() { return password; }
	public void setPassword(String password) { this.password = password; }
	public String getContact() { return contact; }
	public void setContact(String contact) { this.contact = contact; }
	public Role getRole() { return role; }
	public void setRole(Role role) { this.role = role; }

	public static AuthBuilder builder() { return new AuthBuilder(); }

	public static class AuthBuilder {
		private final Auth auth = new Auth();
		public AuthBuilder id(long id) { auth.id = id; return this; }
		public AuthBuilder name(String name) { auth.name = name; return this; }
		public AuthBuilder email(String email) { auth.email = email; return this; }
		public AuthBuilder password(String password) { auth.password = password; return this; }
		public AuthBuilder contact(String contact) { auth.contact = contact; return this; }
		public AuthBuilder role(Role role) { auth.role = role; return this; }
		public Auth build() { return auth; }
	}
	
}
