package com.klef.soa.sdp.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserDTO 
{
	private Long id;
	private String fullName;
	private String email;
	private String phone;
	private String address;
	private String city;
	private Boolean status;

	public Long getId() { return id; }
	public void setId(Long id) { this.id = id; }

	public String getFullName() { return fullName; }
	public void setFullName(String fullName) { this.fullName = fullName; }

	public String getEmail() { return email; }
	public void setEmail(String email) { this.email = email; }

	public String getPhone() { return phone; }
	public void setPhone(String phone) { this.phone = phone; }

	public String getAddress() { return address; }
	public void setAddress(String address) { this.address = address; }

	public String getCity() { return city; }
	public void setCity(String city) { this.city = city; }

	public Boolean getStatus() { return status; }
	public void setStatus(Boolean status) { this.status = status; }

	public static UserDTOBuilder builder() {
		return new UserDTOBuilder();
	}

	public static class UserDTOBuilder {
		private Long id;
		private String fullName;
		private String email;
		private String phone;
		private String address;
		private String city;
		private Boolean status;

		public UserDTOBuilder id(Long id) { this.id = id; return this; }
		public UserDTOBuilder fullName(String fullName) { this.fullName = fullName; return this; }
		public UserDTOBuilder email(String email) { this.email = email; return this; }
		public UserDTOBuilder phone(String phone) { this.phone = phone; return this; }
		public UserDTOBuilder address(String address) { this.address = address; return this; }
		public UserDTOBuilder city(String city) { this.city = city; return this; }
		public UserDTOBuilder status(Boolean status) { this.status = status; return this; }

		public UserDTO build() {
			UserDTO dto = new UserDTO();
			dto.id = id;
			dto.fullName = fullName;
			dto.email = email;
			dto.phone = phone;
			dto.address = address;
			dto.city = city;
			dto.status = status;
			return dto;
		}
	}
}