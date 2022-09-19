package br.com.onebyone.auto4doc.db.model;

import br.com.onebyone.auto4doc.db.entity.PermissaoEntity;
import br.com.onebyone.auto4doc.db.entity.UsuarioEntity;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@Slf4j
public class JwtUtils {

  @Value("${jwt.secret}")
  private String secret;

  @Value("${jwt.expiration}")
  private Long expiration;

  public String generateJwtToken(Authentication authentication) {
    UsuarioEntity usuario = (UsuarioEntity) authentication.getPrincipal();

    Date now = new Date();
    Date expiracao = new Date(now.getTime()  + expiration);

    String permissoes = getPermissoes(authentication);
    Map<String, Object> map = new HashMap<>();
    map.put("permissoes", permissoes);

    return Jwts.builder()
            .setIssuer("Auto4Doc")
            .setClaims(map)
            .setSubject(usuario.getEmail())
            .setIssuedAt(now)
            .setExpiration(expiracao)
            .signWith(SignatureAlgorithm.HS256, secret)
            .compact();
  }

  public String generateTokenFromEmail(String email) {
    return Jwts.builder().setSubject(email).setIssuedAt(new Date())
        .setExpiration(new Date((new Date()).getTime() + expiration)).signWith(SignatureAlgorithm.HS512, secret)
        .compact();
  }

  public String getEmailFromJwtToken(String authToken) {
    authToken = authToken.replace("Bearer ", "");
    return Jwts.parser().setSigningKey(secret).parseClaimsJws(authToken).getBody().getSubject();
  }

  public boolean validateJwtToken(String authToken) {
    try {
      authToken = authToken.replace("Bearer ", "");
      Jwts.parser().setSigningKey(secret).parseClaimsJws(authToken);
      return true;
    } catch (Exception e) {
      log.error(e.getMessage());
    }

    return false;
  }

  private String getPermissoes(Authentication authentication) {
    UsuarioEntity usuario = (UsuarioEntity) authentication.getPrincipal();
    List<PermissaoEntity> permissaoList = usuario.getPermissao();
    return permissaoList.stream()
            .map(PermissaoEntity::getDescricao)
            .collect(Collectors.joining(" | ", "{", "}"));
  }

}