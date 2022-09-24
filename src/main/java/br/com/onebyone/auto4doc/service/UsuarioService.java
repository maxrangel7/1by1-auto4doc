package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.config.MailConfig;
import br.com.onebyone.auto4doc.db.entity.UsuarioEntity;
import br.com.onebyone.auto4doc.db.repository.UsuarioRepository;
import br.com.onebyone.auto4doc.util.ExcelFileCreator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.io.File;
import java.math.BigInteger;
import java.security.MessageDigest;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;

@Slf4j
@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final MailConfig mailConfig;

    UsuarioService(UsuarioRepository usuarioRepository, MailConfig mailConfig) {
        this.usuarioRepository = usuarioRepository;
        this.mailConfig = mailConfig;
    }

    public UsuarioEntity criaUsuario(UsuarioEntity usuario) {
        usuario.setSenha(new BCryptPasswordEncoder().encode(usuario.getPassword()));
        return usuarioRepository.save(usuario);
    }

    public UsuarioEntity alterarUsuario(UsuarioEntity usuario) {
        usuario.setSenha(new BCryptPasswordEncoder().encode(usuario.getPassword()));
        usuario.setPrimeiroAcesso(false);
        return usuarioRepository.save(usuario);
    }

    public Page<UsuarioEntity> listaUsuarios(String filter, Pageable pageable) {
        if (!StringUtils.hasLength(filter)) {
            return usuarioRepository.findAll(pageable);
        }
        return usuarioRepository.findByNomeContainingOrEmailContaining(filter, filter, pageable);
    }

    public Page<UsuarioEntity> listaUsuariosEmpresa(String codigo, Pageable pageable) {
        return usuarioRepository.findAllByEmpresa(codigo, pageable);
    }


    public UsuarioEntity findById(Integer id) {
        return usuarioRepository.findById(id).orElse(null);
    }

    public UsuarioEntity findByEmail(String email) {
        return usuarioRepository.findByEmail(email).orElse(null);
    }

    @Transactional()
    public void apagaUsuario(String email) throws Exception {
        UsuarioEntity usuario = usuarioRepository.findByEmail(email).orElseThrow(() -> new Exception("Usuário não encontrado"));
        usuario.setDeletado(true);
        usuario.setAtivo(false);
    }

    public File exportAll(String filter) throws Exception {
        Page<UsuarioEntity> usuarios = listaUsuarios(filter, Pageable.unpaged());

        DateFormat dateFormat = new SimpleDateFormat("dd-MM-yyyy");
        String filename = String.format("Usuarios_%s.xlsx", dateFormat.format(new Date()));

        return new ExcelFileCreator().createFile(usuarios.getContent(), filename);
    }

    public void resetPassword(String email) throws Exception {
        UsuarioEntity user = usuarioRepository.findByEmail(email).orElseThrow(Exception::new);
        String password = passwordGenerator(email + new Date());
        user.setSenha(new BCryptPasswordEncoder().encode(password));
        user.setPrimeiroAcesso(true);
        usuarioRepository.save(user);

        String subject = "Auto4Doc - Esqueceu a senha?";
        String message = "Uma solicitação para criar obter nova senha para seu usuário foi feita\n\n" +
                "Segue nova senha: " + password + "\n\n" +
                "Acesse o site para efetuar o login";
        mailConfig.send(user.getEmail(), subject, message);
    }

    public String passwordGenerator(String value) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-1");
        digest.reset();
        digest.update(value.getBytes("utf8"));
        return String.format("%040x", new BigInteger(1, digest.digest()));
    }
}
