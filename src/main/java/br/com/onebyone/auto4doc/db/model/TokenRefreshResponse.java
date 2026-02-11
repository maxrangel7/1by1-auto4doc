package br.com.onebyone.auto4doc.db.model;

import lombok.Data;
import lombok.Getter;

@Data
public class TokenRefreshResponse {
  @Getter
  private String accessToken;
  @Getter
  private String refreshToken;

  public TokenRefreshResponse(String accessToken, String refreshToken) {
    this.accessToken = accessToken;
    this.refreshToken = refreshToken;
  }
}
