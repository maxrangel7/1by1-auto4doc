package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.config.MailConfig;
import br.com.onebyone.auto4doc.db.entity.PermissaoEntity;
import br.com.onebyone.auto4doc.db.entity.UsuarioEmpresaEstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.UsuarioEntity;
import br.com.onebyone.auto4doc.db.entity.UsuarioPermissaoEntity;
import br.com.onebyone.auto4doc.db.model.UsuarioPermissaoId;
import br.com.onebyone.auto4doc.db.repository.UsuarioEmpresaEstabelecimentoRepository;
import br.com.onebyone.auto4doc.db.repository.UsuarioPermissaoRepository;
import br.com.onebyone.auto4doc.db.repository.UsuarioRepository;
import br.com.onebyone.auto4doc.exception.UsuarioException;
import br.com.onebyone.auto4doc.model.EstabelecimentoDTO;
import br.com.onebyone.auto4doc.model.UsuarioDTO;
import br.com.onebyone.auto4doc.model.UsuarioExternoDTO;
import br.com.onebyone.auto4doc.util.ExcelFileCreator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.io.File;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.*;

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

    public UsuarioEntity criaUsuario(UsuarioDTO usuarioDTO) {
        UsuarioEntity novoUsuario = new UsuarioEntity();
        novoUsuario.setNome(usuarioDTO.getNome());
        novoUsuario.setEmail(usuarioDTO.getEmail());
        novoUsuario.setPerfil(usuarioDTO.getPerfil());
        novoUsuario.setNotifica(usuarioDTO.isNotifica());
        novoUsuario.setAtivo(usuarioDTO.isAtivo());
        novoUsuario.setPrimeiroAcesso(true);

        // Generate temporary password
        String password = getRandomString();
        novoUsuario.setSenha(new BCryptPasswordEncoder().encode(password));

        // Generate list of PermissaoEntity
        PermissaoEntity permissao = new PermissaoEntity();
        permissao.setId(usuarioDTO.getPerfil());
        novoUsuario.setPermissao(Collections.singleton(permissao));

        UsuarioEntity usuarioCriado = usuarioRepository.save(novoUsuario);

        // Generate list of EstabelecimentoEntity
        for (EstabelecimentoDTO estabelecimento : usuarioDTO.getEstabelecimentos()) {
            UsuarioEmpresaEstabelecimentoEntity usuarioEmpresaEstabelecimento =
                    new UsuarioEmpresaEstabelecimentoEntity(usuarioCriado.getId(), estabelecimento.getEmpresaId(), estabelecimento.getId());
            usuarioEmpresaEstabelecimentoRepository.save(usuarioEmpresaEstabelecimento);
        }

        // Send email temporary password
        sendEmailTemporaryPassword(novoUsuario.getEmail(), password);

        return usuarioRepository.findById(usuarioCriado.getId()).orElse(new UsuarioEntity());
    }

    public UsuarioEntity criaUsuarioExterno(UsuarioExternoDTO usuarioExterno) {
        UsuarioEntity usuario = new UsuarioEntity();
        usuario.setNome(usuarioExterno.getNome());
        usuario.setEmpresaUsuarioExterno(usuarioExterno.getEmpresa());
        usuario.setEmail(usuarioExterno.getEmail());
        // Default
        usuario.setPerfil(10);
        usuario.setAtivo(true);
        usuario.setNotifica(false);
        usuario.setExterno(true);
        usuario.setTermoUsoAceito(true);
        usuario.setDhTermoUsoAceito(LocalDate.now());
        usuario.setPrimeiroAcesso(true);

        UsuarioEntity novoUsuario = usuarioRepository.save(usuario);

        // Add the new permission
        usuarioPermissaoRepository.save(new UsuarioPermissaoEntity(new UsuarioPermissaoId(novoUsuario.getId(), 10)));

        try {
            registerPassword(usuario.getEmail());
        } catch (Exception e) {
            log.error(e.toString());
        }
        return usuarioRepository.findById(novoUsuario.getId()).orElse(null);
    }


    public UsuarioEntity alteraUsuario(Integer id, UsuarioDTO usuarioAlterado) {
        // Remove all user permissions from the database
        List<UsuarioPermissaoEntity> usuarioPermissaoEntities =
                usuarioPermissaoRepository.findByUsuarioId(id);
        usuarioPermissaoRepository.deleteAll(usuarioPermissaoEntities);
        usuarioPermissaoRepository.flush();

        // Add the new permission
        usuarioPermissaoRepository.save(new UsuarioPermissaoEntity(new UsuarioPermissaoId(id, usuarioAlterado.getPerfil())));

        // Remove all user estabelecimentos from the database
        List<UsuarioEmpresaEstabelecimentoEntity> usuarioEmpresaEstabelecimentoEntities =
                usuarioEmpresaEstabelecimentoRepository.findByUsuarioId(id);
        usuarioEmpresaEstabelecimentoRepository.deleteAll(usuarioEmpresaEstabelecimentoEntities);

        // Add the new estabelecimentos
        for (EstabelecimentoDTO estabelecimento : usuarioAlterado.getEstabelecimentos()) {
            UsuarioEmpresaEstabelecimentoEntity usuarioEmpresaEstabelecimento =
                    new UsuarioEmpresaEstabelecimentoEntity(id, estabelecimento.getEmpresaId(), estabelecimento.getId());
            usuarioEmpresaEstabelecimentoRepository.saveAndFlush(usuarioEmpresaEstabelecimento);
        }
        return usuarioRepository.findById(id)
                .map(usuario -> {
                    usuario.setNome(usuarioAlterado.getNome());
                    usuario.setEmail(usuarioAlterado.getEmail());
                    usuario.setPerfil(usuarioAlterado.getPerfil());
                    usuario.setAtivo(usuarioAlterado.isAtivo());
                    usuario.setNotifica(usuarioAlterado.isNotifica());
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
        if (usuarios.isEmpty()) {
            return null;
        }
        String filename = String.format("usuarios_%s.xlsx", dateFormat.format(new Date()));
        return new ExcelFileCreator().createFile(usuarios.getContent(), filename);
    }

    private void sendEmailTemporaryPassword(String email, String temporaryPassword) {
        String subject = "Auto4Doc - Cadastro de senha";

        String message = "<h3>Cadastro de senha</h3>\n" +
                "<p>Bem-vindo! Segue senha provisória para acesso ao Auto4Doc.</p>\n" +
                "<p>Senha: " + temporaryPassword + "</p>\n" +
                "<a href=\"https://main.d2p9m1kkmgjo3.amplifyapp.com/login/\">Acesso ao Auto4DOC</a>\n" +
                "<p><br></p>\n" +
                "<p>Equipe Auto4DOC</p>";

        mailConfig.send(email, subject, message);
    }

    public void registerPassword(String email) throws Exception {
        UsuarioEntity user = usuarioRepository.findByEmail(email).orElseThrow(Exception::new);
        String password = getRandomString();
        user.setSenha(new BCryptPasswordEncoder().encode(password));
        user.setPrimeiroAcesso(true);
        usuarioRepository.save(user);

        String subject = "Auto4Doc - Cadastro de senha";

        String message = "<h3>Cadastro de senha</h3>\n" +
                "<p>Bem-vindo! Segue senha provisória para acesso ao Auto4Doc.</p>\n" +
                "<p>Senha: " + password + "</p>\n" +
                "<a href=\"https://main.d2p9m1kkmgjo3.amplifyapp.com/login/\">Acesso ao Auto4DOC</a>\n" +
                "<p><br></p>\n" +
                "<p>Equipe Auto4DOC</p>";

        mailConfig.send(user.getEmail(), subject, message);
    }

    public void resetPassword(String email) throws UsuarioException {
        //UsuarioEntity user = usuarioRepository.findByEmail(email).orElseThrow(Exception::new);
        Optional<UsuarioEntity> optionalUsuarioEntity = usuarioRepository.findByEmail(email);
        if (optionalUsuarioEntity.isPresent()) {
            UsuarioEntity user = optionalUsuarioEntity.get();
            String password = getRandomString();
            user.setSenha(new BCryptPasswordEncoder().encode(password));
            user.setPrimeiroAcesso(true);
            usuarioRepository.save(user);

            String subject = "Auto4Doc - Recuperação de senha";

            String message = "<h3>Recuperação de senha</h3>\n" +
                    "<p>Conforme sua solicitação, segue senha provisória para acesso ao Auto4Doc.</p>\n" +
                    "<p>Senha: " + password + "</p>\n" +
                    "<a href=\"https://main.d2p9m1kkmgjo3.amplifyapp.com/login/\">Acesso ao Auto4DOC</a>\n" +
                    "<p><br></p>\n" +
                    "<p>Equipe Auto4DOC</p>";

            mailConfig.send(user.getEmail(), subject, message);
        } else {
            throw new UsuarioException("E-mail " + email + " não existe no cadastro de Usuários.");
        }
    }

    public UsuarioEntity changePassword(UsuarioEntity usuario, String oldPassword, String newPassword) throws Exception {
        BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder();

        if (bcrypt.matches(oldPassword, usuario.getPassword())) {
            usuario.setSenha(bcrypt.encode(newPassword));
            usuario.setPrimeiroAcesso(false);
            return usuarioRepository.save(usuario);
        } else {
            throw new UsuarioException("Senha atual inválida");
        }
    }

    private String getRandomString() {
        int length = 10; // String with length 10
        String characters = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJLMNOPQRSTUVWXYZ1234567890!@#$%^&*()_+";
        StringBuilder result = new StringBuilder();

        Random rand;
        try {
            rand = SecureRandom.getInstanceStrong();
            while(length > 0) {
                result.append(characters.charAt(rand.nextInt(characters.length())));
                length--;
            }
        } catch (NoSuchAlgorithmException e) {
            log.error(e.toString());
        }
        return result.toString();
    }
}
