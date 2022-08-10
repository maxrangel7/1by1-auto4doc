package br.com.onebyone.auto4doc.config.security;

import br.com.onebyone.auto4doc.db.entity.PermissaoEntity;
import br.com.onebyone.auto4doc.db.entity.UsuarioEntity;
import br.com.onebyone.auto4doc.db.repository.UsuarioRepository;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class UsuarioDetailsService implements UserDetailsService {
    private final UsuarioRepository usuarioRepository;

    public UsuarioDetailsService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        Optional<UsuarioEntity> usuarioOptional = usuarioRepository.findByEmail(email);
        if (usuarioOptional.isPresent()) {
            return usuarioOptional.get();
        }
        throw new UsernameNotFoundException("Usuário não cadastrado");
    }

    private Collection<? extends GrantedAuthority> getPermissoes(UsuarioEntity usuario) {
        Set<SimpleGrantedAuthority> authorities = new HashSet<>();
        List permissaoList = usuario.getPermissao();
        permissaoList.forEach(v -> authorities.add(new SimpleGrantedAuthority(((PermissaoEntity) v).getDescricao().toUpperCase())));
        return authorities;
    }
}
