package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.Usuario;
import br.com.onebyone.auto4doc.db.repository.UsuarioRepository;
import com.mysql.cj.util.StringUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;

    UsuarioService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }
    public Usuario criaUsuario(Usuario usuario) {
        usuario.setSenha(new BCryptPasswordEncoder().encode(usuario.getPassword()));
        return usuarioRepository.save(usuario);
    }

    public Page<Usuario> listaUsuarios(String filter, Pageable pageable) {
        if(StringUtils.isNullOrEmpty(filter)) {
            return usuarioRepository.findAll(pageable);
        }
        return usuarioRepository.findByNomeContainingOrEmailContaining(filter, filter, pageable);
    }

    @Transactional()
    public void apagaUsuario(String email) throws Exception {
        Usuario usuario = usuarioRepository.findByEmail(email).orElseThrow(() -> new Exception("Usuário não encontrado"));
        usuario.setAtivo("N");
    }
}
