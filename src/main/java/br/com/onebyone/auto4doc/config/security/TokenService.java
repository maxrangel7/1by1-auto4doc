package br.com.onebyone.auto4doc.config.security;

import br.com.onebyone.auto4doc.db.entity.PermissaoEntity;
import br.com.onebyone.auto4doc.db.entity.UsuarioEntity;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class TokenService {

    @Value("${jwt.expiration}")
    private String expiration;

    @Value("${jwt.secret}")
    private String secret;

    public String gerarToken(Authentication authentication) {
        UsuarioEntity logado = (UsuarioEntity) authentication.getPrincipal();
        String permissoes = getPermissoes(authentication);
        Date hj = new Date();
        Date expiracao = new Date(hj.getTime() + Long.parseLong(expiration));
        Map<String, Object> map = new HashMap<>();
        map.put("permissoes", permissoes);
        return Jwts.builder()
                .setIssuer("Auto4Doc")
                .setClaims(map)
                .setSubject(logado.getId().toString())
                .setIssuedAt(hj)
                .setExpiration(expiracao)
                .signWith(SignatureAlgorithm.HS256, secret)
                .compact();
    }

    public boolean isTokenValid(String token) {
        try {
            Jwts.parser().setSigningKey(this.secret).parseClaimsJws(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public Long getIdUsuario(String token) {
        Claims body = Jwts.parser().setSigningKey(this.secret).parseClaimsJws(token).getBody();
        return Long.parseLong(body.getSubject());
    }

    public String getPermissoes(Authentication authentication) {
        UsuarioEntity usuario = (UsuarioEntity) authentication.getPrincipal();
        List<PermissaoEntity> permissaoList = usuario.getPermissao();
        return permissaoList.stream()
                .map(PermissaoEntity::getDescricao)
                .collect(Collectors.joining(" | ", "{", "}"));
    }
}
