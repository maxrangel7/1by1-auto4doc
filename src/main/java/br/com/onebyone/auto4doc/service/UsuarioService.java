package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.UsuarioEntity;
import br.com.onebyone.auto4doc.db.repository.NotaFiscalFilter;
import br.com.onebyone.auto4doc.db.repository.UsuarioRepository;
import br.com.onebyone.auto4doc.util.ExcelFileCreator;
import com.mysql.cj.util.StringUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.TypedQuery;
import javax.persistence.criteria.CriteriaBuilder;
import javax.persistence.criteria.CriteriaQuery;
import javax.persistence.criteria.Predicate;
import javax.persistence.criteria.Root;
import java.io.File;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

@Slf4j
@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;

    UsuarioService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }
    public UsuarioEntity criaUsuario(UsuarioEntity usuario) {
        usuario.setSenha(new BCryptPasswordEncoder().encode(usuario.getPassword()));
        return usuarioRepository.save(usuario);
    }

    public Page<UsuarioEntity> listaUsuarios(String filter, Pageable pageable) {
        if(StringUtils.isNullOrEmpty(filter)) {
            return usuarioRepository.findAll(pageable);
        }
        return usuarioRepository.findByNomeContainingOrEmailContaining(filter, filter, pageable);
    }

    public UsuarioEntity findById(Long id) {
        return usuarioRepository.findById(id).orElse(null);
    }


    @Transactional()
    public void apagaUsuario(String email) throws Exception {
        UsuarioEntity usuario = usuarioRepository.findByEmail(email).orElseThrow(() -> new Exception("Usuário não encontrado"));
        usuario.setIsDeleted("S");
        usuario.setAtivo("N");
    }

    public File exportAll(String filter) throws Exception {
        Page<UsuarioEntity> usuarios = listaUsuarios(filter, Pageable.unpaged());

        DateFormat dateFormat = new SimpleDateFormat("dd-MM-yyyy");
        String filename = String.format("Usuarios_%s.xls", dateFormat.format(new Date()));

        return new ExcelFileCreator().createFile(usuarios.getContent(), filename);

    }
}
