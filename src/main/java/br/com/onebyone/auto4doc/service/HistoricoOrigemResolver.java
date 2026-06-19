package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.UsuarioEntity;
import br.com.onebyone.auto4doc.model.OrigemHistorico;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class HistoricoOrigemResolver {

    private final UsuarioService usuarioService;

    public HistoricoOrigemResolver(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    public OrigemHistorico resolver(Authentication authentication) {
        Authentication auth = authentication;
        if (auth == null) {
            auth = SecurityContextHolder.getContext().getAuthentication();
        }
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            log.warn("Historico origem nao resolvida: autenticacao ausente ou anonima");
            return new OrigemHistorico("Sistema", null);
        }

        Object principal = auth.getPrincipal();
        if (principal instanceof UsuarioEntity) {
            UsuarioEntity usuario = (UsuarioEntity) principal;
            String nome = StringUtils.isNotBlank(usuario.getNome()) ? usuario.getNome() : usuario.getEmail();
            return new OrigemHistorico(nome, usuario.getId());
        }

        String email = auth.getName();
        if (StringUtils.isBlank(email)) {
            log.warn("Historico origem nao resolvida: nome de autenticacao vazio");
            return new OrigemHistorico("Sistema", null);
        }

        UsuarioEntity usuario = usuarioService.findByEmail(email);
        if (usuario != null) {
            String nome = StringUtils.isNotBlank(usuario.getNome()) ? usuario.getNome() : email;
            return new OrigemHistorico(nome, usuario.getId());
        }
        return new OrigemHistorico(email, null);
    }
}
