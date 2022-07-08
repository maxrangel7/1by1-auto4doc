package br.com.onebyone.auto4doc.config.security;

import br.com.onebyone.auto4doc.db.entity.Permissao;
import br.com.onebyone.auto4doc.db.entity.Usuario;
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

@Service
public class TokenService {

    @Value("${jwt.expiration}")
    private String expiration;

    @Value("${jwt.secret}")
    private String secret;

    public String gerarToken(Authentication authentication){
        Usuario logado = (Usuario) authentication.getPrincipal();
        String permissao = capturarPermissao(authentication);
        Date hj = new Date();
        Date expiracao = new Date(hj.getTime() + Long.parseLong(expiration));
        Map<String, Object> map = new HashMap<>();
        map.put("permissao", permissao);
        map.put("user", logado.getId());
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
        try{
            Jwts.parser().setSigningKey(this.secret).parseClaimsJws(token);
            return true;
        }
        catch (Exception e){
            return false;
        }
    }

    public Long getIdUsuario(String token) {
            Claims body = Jwts.parser().setSigningKey(this.secret).parseClaimsJws(token).getBody();
            return Long.parseLong(body.getSubject());
    }

    public String capturarPermissao(Authentication authentication){
        Usuario usuario = (Usuario)authentication.getPrincipal();
        List<Permissao> lista = usuario.getPermissoes();
        return lista.get(0).getDescricao();
    }
}
