package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.config.MailConfig;
import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.UsuarioEmpresaEstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.UsuarioEntity;
import br.com.onebyone.auto4doc.db.entity.UsuarioPermissaoEntity;
import br.com.onebyone.auto4doc.db.model.UsuarioPermissaoId;
import br.com.onebyone.auto4doc.db.repository.UsuarioEmpresaEstabelecimentoRepository;
import br.com.onebyone.auto4doc.db.repository.UsuarioPermissaoRepository;
import br.com.onebyone.auto4doc.db.repository.UsuarioRepository;
import br.com.onebyone.auto4doc.exception.UsuarioException;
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
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;

@Slf4j
@Service
public class UsuarioService {
    private final UsuarioEmpresaEstabelecimentoRepository usuarioEmpresaEstabelecimentoRepository;
    private final UsuarioPermissaoRepository usuarioPermissaoRepository;
    private final UsuarioRepository usuarioRepository;
    private final MailConfig mailConfig;
    private final DateFormat dateFormat = new SimpleDateFormat("yyyyMMddHHmmss");

    UsuarioService(UsuarioEmpresaEstabelecimentoRepository usuarioEmpresaEstabelecimentoRepository,
                   UsuarioPermissaoRepository usuarioPermissaoRepository,
                   UsuarioRepository usuarioRepository,
                   MailConfig mailConfig) {
        this.usuarioEmpresaEstabelecimentoRepository = usuarioEmpresaEstabelecimentoRepository;
        this.usuarioPermissaoRepository = usuarioPermissaoRepository;
        this.usuarioRepository = usuarioRepository;
        this.mailConfig = mailConfig;
    }

    public UsuarioEntity criaUsuario(UsuarioEntity usuario) {
        usuario.setSenha(new BCryptPasswordEncoder().encode(usuario.getPassword()));
        return usuarioRepository.save(usuario);
    }

    public UsuarioEntity criaUsuarioExterno(UsuarioEntity usuario) {
        //usuario.setSenha(new BCryptPasswordEncoder().encode(usuario.getPassword()));
        usuario.setPerfil(10);
        usuario.setExterno(true);
        usuario.setTermoUsoAceito(true);
        usuario.setDhTermoUsoAceito(LocalDate.now());
        usuario.setPrimeiroAcesso(true);
        UsuarioEntity novoUsuario = usuarioRepository.save(usuario);

        // Add the new permission
        UsuarioPermissaoEntity usuarioPermissao =
                usuarioPermissaoRepository.save(new UsuarioPermissaoEntity(new UsuarioPermissaoId(novoUsuario.getId(), 10)));

        try {
            resetPassword(usuario.getEmail());
        } catch (Exception e) {
            log.error(e.toString());
        }
        return usuarioRepository.findById(usuarioPermissao.getUsuarioPermissaoId().getUsuarioId()).orElse(null);
    }


    public UsuarioEntity alteraUsuario(Integer id, UsuarioEntity novoUsuario) {
        // Remove all user permissions from the database
        List<UsuarioPermissaoEntity> usuarioPermissaoEntities =
                usuarioPermissaoRepository.findByUsuarioId(id);
        usuarioPermissaoRepository.deleteAll(usuarioPermissaoEntities);
        usuarioPermissaoRepository.flush();

        // Add the new permission
        usuarioPermissaoRepository.save(new UsuarioPermissaoEntity(new UsuarioPermissaoId(id, novoUsuario.getPerfil())));

        // Remove all user estabelecimentos from the database
        List<UsuarioEmpresaEstabelecimentoEntity> usuarioEmpresaEstabelecimentoEntities =
                usuarioEmpresaEstabelecimentoRepository.findByUsuarioId(id);
        usuarioEmpresaEstabelecimentoRepository.deleteAll(usuarioEmpresaEstabelecimentoEntities);

        // Add the new estabelecimentos
        for (EstabelecimentoEntity estabelecimento : novoUsuario.getEstabelecimentos()) {
            UsuarioEmpresaEstabelecimentoEntity usuarioEmpresaEstabelecimento =
                    new UsuarioEmpresaEstabelecimentoEntity(id, estabelecimento.getEmpresaId(), estabelecimento.getId());
            usuarioEmpresaEstabelecimentoRepository.saveAndFlush(usuarioEmpresaEstabelecimento);
        }
        return usuarioRepository.findById(id)
                .map(usuario -> {
                    usuario.setNome(novoUsuario.getNome());
                    usuario.setEmail(novoUsuario.getEmail());
                    usuario.setPerfil(novoUsuario.getPerfil());
                    usuario.setAtivo(novoUsuario.isAtivo());
                    usuario.setNotifica(novoUsuario.isNotifica());
                    usuario.setPrimeiroAcesso(false);
                    return usuarioRepository.save(usuario);
                })
                .orElse(null);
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
        String filename = String.format("usuarios_%s.xlsx", dateFormat.format(new Date()));

        return new ExcelFileCreator().createFile(usuarios.getContent(), filename);
    }

    public File exportByEmpresa(String empresa) throws Exception {
        Page<UsuarioEntity> usuarios = listaUsuariosEmpresa(empresa, Pageable.unpaged());
        String filename = String.format("usuarios_%s.xlsx", dateFormat.format(new Date()));

        return new ExcelFileCreator().createFile(usuarios.getContent(), filename);
    }


    public void resetPassword(String email) throws Exception {
        UsuarioEntity user = usuarioRepository.findByEmail(email).orElseThrow(Exception::new);
        String password = passwordGenerator(email + new Date());
        user.setSenha(new BCryptPasswordEncoder().encode(password));
        user.setPrimeiroAcesso(true);
        usuarioRepository.save(user);

        String subject = "Auto4Doc - Esqueceu a senha?";
        String message = "Uma solicitação para criar obter nova senha para seu usuário foi feita<br><br>" +
                "Segue nova senha: " + password + "<br><br>" +
                "Acesse o site para efetuar o login";
        mailConfig.send(user.getEmail(), subject, message);
    }

    public UsuarioEntity changePassword(UsuarioEntity usuario, String oldPassword, String newPassword) throws Exception {
        BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder();

        if (bcrypt.matches(oldPassword, usuario.getPassword())) {
            usuario.setSenha(bcrypt.encode(newPassword));
            usuario.setPrimeiroAcesso(false);
            return usuarioRepository.save(usuario);
        } else {
            throw new UsuarioException("Senha atual inválida.");
        }
    }

    public String passwordGenerator(String value) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-1");
        digest.reset();
        digest.update(value.getBytes(StandardCharsets.UTF_8));
        return String.format("%040x", new BigInteger(1, digest.digest()));
    }
}
