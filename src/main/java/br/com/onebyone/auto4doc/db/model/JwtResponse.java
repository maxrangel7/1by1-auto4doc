package br.com.onebyone.auto4doc.db.model;

import lombok.Data;

import java.util.List;

@Data
public class JwtResponse {
	private String accessToken;
	private String type = "Bearer";
	private String refreshToken;
	private Integer id;
	private String username;
	private String email;
	private List<String> roles;

	public JwtResponse(String accessToken, String refreshToken, Integer id, String username, String email, List<String> roles) {
		this.accessToken = accessToken;
		this.refreshToken = refreshToken;
		this.id = id;
		this.username = username;
		this.email = email;
		this.roles = roles;
	}
}