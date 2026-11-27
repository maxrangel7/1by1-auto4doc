package br.com.onebyone.rec4doc.service;

import br.com.onebyone.rec4doc.config.AwsS3Config;
import br.com.onebyone.rec4doc.db.entity.*;
import br.com.onebyone.rec4doc.db.model.UsuarioPermissaoId;
import br.com.onebyone.rec4doc.db.repository.*;
import br.com.onebyone.rec4doc.exception.UsuarioException;
import br.com.onebyone.rec4doc.model.EstabelecimentoDTO;
import br.com.onebyone.rec4doc.model.UsuarioDTO;
import br.com.onebyone.rec4doc.model.UsuarioExternoDTO;
import br.com.onebyone.rec4doc.model.UsuarioReportDTO;
import br.com.onebyone.rec4doc.model.transformation.UsuarioEntityToUsuarioReportDTO;
import br.com.onebyone.rec4doc.util.ExcelFileCreator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.mail.MessagingException;
import java.io.File;
import java.io.IOException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.*;

@Slf4j
@Service
public class UsuarioService {
    private static final long MAX_FOTO_SIZE_BYTES = 5 * 1024 * 1024; // 10MB
    private static final String ALLOWED_IMAGE_TYPES = "image/jpeg,image/png,image/gif,image/webp";

    private final UsuarioEmpresaEstabelecimentoRepository usuarioEmpresaEstabelecimentoRepository;
    private final UsuarioPermissaoRepository usuarioPermissaoRepository;
    private final UsuarioRepository usuarioRepository;
    private final UsuarioPorEmpresaRepository usuarioPorEmpresaRepository;
    private final EmailSenderService emailSenderService;
    private final DocumentService documentService;
    private final AwsS3Config awsS3Config;
    private final DateFormat dateFormat = new SimpleDateFormat("yyyyMMddHHmmss");

    UsuarioService(UsuarioEmpresaEstabelecimentoRepository usuarioEmpresaEstabelecimentoRepository,
                   UsuarioPermissaoRepository usuarioPermissaoRepository,
                   UsuarioRepository usuarioRepository, UsuarioPorEmpresaRepository usuarioPorEmpresaRepository,
                   EmailSenderService emailSenderService, DocumentService documentService, AwsS3Config awsS3Config) {
        this.usuarioEmpresaEstabelecimentoRepository = usuarioEmpresaEstabelecimentoRepository;
        this.usuarioPermissaoRepository = usuarioPermissaoRepository;
        this.usuarioRepository = usuarioRepository;
        this.usuarioPorEmpresaRepository = usuarioPorEmpresaRepository;
        this.emailSenderService = emailSenderService;
        this.documentService = documentService;
        this.awsS3Config = awsS3Config;
    }

    public UsuarioEntity criaUsuario(UsuarioDTO usuarioDTO) throws MessagingException {
        UsuarioEntity usuario = new UsuarioEntity();
        usuario.setNome(usuarioDTO.getNome());
        usuario.setEmail(usuarioDTO.getEmail());
        usuario.setPerfil(usuarioDTO.getPerfil());
        usuario.setNotifica(usuarioDTO.isNotifica());
        usuario.setAtivo(usuarioDTO.isAtivo());
        usuario.setPrimeiroAcesso(true);

        // Set temporary password
        String password = getRandomString();
        usuario.setSenha(encriptPassword(password));

        // Set list of PermissaoEntity
        PermissaoEntity permissao = new PermissaoEntity();
        permissao.setId(usuarioDTO.getPerfil());
        usuario.setPermissao(Collections.singleton(permissao));

        UsuarioEntity usuarioCriado;
        try {
            usuarioCriado = usuarioRepository.save(usuario);
        } catch (Exception e) {
            throw new RuntimeException(NestedExceptionUtils.getMostSpecificCause(e).getMessage());
        }

        // Generate list of EstabelecimentoEntity
        for (EstabelecimentoDTO estabelecimento : usuarioDTO.getEstabelecimentos()) {
            UsuarioEmpresaEstabelecimentoEntity usuarioEmpresaEstabelecimento =
                    new UsuarioEmpresaEstabelecimentoEntity(usuarioCriado.getId(), estabelecimento.getEmpresaId(), estabelecimento.getId());
            usuarioEmpresaEstabelecimentoRepository.save(usuarioEmpresaEstabelecimento);
        }

        // Send email with temporary password
        String subject = "Rec4Doc - Cadastro de usuário";
        Map<String, Object> templateModel = new HashMap<>();
        templateModel.put("nome", usuario.getNome());
        templateModel.put("senha", password);
        emailSenderService.sendMessageUsingThymeleafTemplate(
                usuario.getEmail(),
                subject,"novo-cadastro", templateModel);

        return usuarioRepository.findById(usuarioCriado.getId()).orElse(new UsuarioEntity());
    }

    public UsuarioEntity criaUsuarioExterno(UsuarioExternoDTO usuarioExterno) throws UsuarioException, MessagingException {
        Optional<UsuarioEntity> usuarioJaExiste = usuarioRepository.findByEmail(usuarioExterno.getEmail());
        if (usuarioJaExiste.isPresent()) throw new UsuarioException(usuarioExterno.getEmail() + " já cadastrado.");

        UsuarioEntity usuario = new UsuarioEntity();
        usuario.setNome(usuarioExterno.getNome());
        usuario.setEmpresaUsuarioExterno(usuarioExterno.getEmpresaUsuarioExterno());
        usuario.setEmail(usuarioExterno.getEmail());
        usuario.setNotifica(usuarioExterno.isNotifica());

        // Default
        usuario.setPerfil(10);
        usuario.setAtivo(true);
        usuario.setExterno(true);
        usuario.setTermoUsoAceito(true);
        usuario.setDhTermoUsoAceito(LocalDate.now());
        usuario.setPrimeiroAcesso(true);

        // Set permission (external user)
        PermissaoEntity permissao = new PermissaoEntity();
        permissao.setId(10);
        usuario.setPermissao(Collections.singleton(permissao));

        // Set temporary password
        String password = getRandomString();
        usuario.setSenha(encriptPassword(password));

        // Send email
        String subject = "Rec4Doc - Cadastro de usuário";
        Map<String, Object> templateModel = new HashMap<>();
        templateModel.put("nome", usuario.getNome());
        templateModel.put("senha", password);
        emailSenderService.sendMessageUsingThymeleafTemplate(
                usuario.getEmail(),
                subject,"novo-cadastro", templateModel);

        return usuarioRepository.save(usuario);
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

    public UsuarioEntity alteraUsuarioExterno(Integer id, UsuarioExternoDTO usuarioExternoAlterado) {
        // Remove all user permissions from the database
        List<UsuarioPermissaoEntity> usuarioPermissaoEntities =
                usuarioPermissaoRepository.findByUsuarioId(id);
        usuarioPermissaoRepository.deleteAll(usuarioPermissaoEntities);
        usuarioPermissaoRepository.flush();

        return usuarioRepository.findById(id)
                .map(usuario -> {
                    usuario.setNome(usuarioExternoAlterado.getNome());
                    usuario.setEmail(usuarioExternoAlterado.getEmail());
                    usuario.setEmpresaUsuarioExterno(usuarioExternoAlterado.getEmpresaUsuarioExterno());
                    usuario.setNotifica(usuarioExternoAlterado.isNotifica());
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

    public List<UsuarioEntity> listAllByEmpresa(String codigo) {
        return usuarioRepository.listAllByEmpresa(codigo);
    }

    public UsuarioEntity findById(Integer id) {
        return usuarioRepository.findById(id).orElse(null);
    }

    public UsuarioEntity findByEmail(String email) {
        return usuarioRepository.findByEmail(email).orElse(null);
    }

    public Optional<UsuarioEmpresaEstabelecimentoEntity> findByEmpresaId(String empresaId) {
        return usuarioEmpresaEstabelecimentoRepository.findByEmpresaId(empresaId);
    }

    public Optional<UsuarioEmpresaEstabelecimentoEntity> findByUsuarioId(Integer usuarioId) {
        return usuarioEmpresaEstabelecimentoRepository.findByUsuarioId(usuarioId)
                .stream()
                .findFirst();
    }

    @Transactional()
    public void apagaUsuario(String email) throws Exception {
        UsuarioEntity usuario = usuarioRepository.findByEmail(email).orElseThrow(() -> new Exception("Usuário não encontrado"));
        usuario.setDeletado(true);
        usuario.setAtivo(false);
    }

    public File exportAll(String filter) throws Exception {
        Page<UsuarioEntity> usuarios = listaUsuarios(filter, Pageable.unpaged());
        if (usuarios.isEmpty()) {
            return null;
        }

        // Convert to UsuarioReportDTO list
        List<UsuarioReportDTO> usuarioReportDTOList = new ArrayList<>();
        for(UsuarioEntity usuario : usuarios.getContent()) {
            usuarioReportDTOList.add(new UsuarioEntityToUsuarioReportDTO().transform(usuario));
        }
        String filename = String.format("usuarios_%s.xlsx", dateFormat.format(new Date()));
        return new ExcelFileCreator().createFile(usuarioReportDTOList, filename);
    }

    public File exportByEmpresa(String empresa) throws Exception {
        Page<UsuarioEntity> usuarios = listaUsuariosEmpresa(empresa, Pageable.unpaged());
        if (usuarios.isEmpty()) {
            return null;
        }

        // Convert to UsuarioReportDTO list
        List<UsuarioReportDTO> usuarioReportDTOList = new ArrayList<>();
        for(UsuarioEntity usuario : usuarios.getContent()) {
            usuarioReportDTOList.add(new UsuarioEntityToUsuarioReportDTO().transform(usuario));
        }
        String filename = String.format("usuarios_%s.xlsx", dateFormat.format(new Date()));
        return new ExcelFileCreator().createFile(usuarioReportDTOList, filename);
    }

    public void resetPassword(String email) throws UsuarioException, MessagingException {
        Optional<UsuarioEntity> optionalUsuarioEntity = usuarioRepository.findByEmail(email);
        if (optionalUsuarioEntity.isPresent()) {
            String password = getRandomString();

            UsuarioEntity user = optionalUsuarioEntity.get();
            user.setSenha(encriptPassword(password));
            user.setPrimeiroAcesso(true);
            usuarioRepository.save(user);

            // Send email
            String subject = "Rec4Doc - Recuperação de senha";
            Map<String, Object> templateModel = new HashMap<>();
            templateModel.put("nome", user.getNome());
            templateModel.put("senha", password);
            emailSenderService.sendMessageUsingThymeleafTemplate(
                    user.getEmail(),
                    subject,"recupera-senha", templateModel);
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

    private String encriptPassword(String password) {
        return new BCryptPasswordEncoder().encode(password);
    }

    public Page<UsuarioPorEmpresaEntity> search(UsuarioPorEmpresaFilter usuarioPorEmpresaFilter, Pageable pageable) {
        return usuarioPorEmpresaRepository.search(usuarioPorEmpresaFilter, pageable);
    }

    public UsuarioEntity uploadFoto(UsuarioEntity usuario, MultipartFile file) throws IOException, UsuarioException {
        if (file == null || file.isEmpty()) {
            return null;
        }
        if (file.getSize() > MAX_FOTO_SIZE_BYTES) {
            throw new UsuarioException("O tamanho da foto não pode exceder 10MB.");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_IMAGE_TYPES.contains(contentType)) {
            throw new UsuarioException("Formato inválido. Use JPEG, PNG, GIF ou WebP.");
        }
        String baseBucket = awsS3Config.getBaseBucketName().replace("//", "");
        String filename = file.getOriginalFilename();
        String s3Key = baseBucket + "/" + AwsS3Config.AVATAR_BUCKET + "/" + usuario.getId() + "/" + filename;
        documentService.sendFileToS3(file, s3Key, baseBucket, contentType);
        String fullPath = "s3://" + s3Key;
        usuario.setFotoUrl(fullPath);
        return usuarioRepository.save(usuario);
    }

    public byte[] getFotoBytes(UsuarioEntity usuario) throws IOException {
        if (usuario == null || !StringUtils.hasText(usuario.getFotoUrl())) {
            return new byte[0];
        }
        String fotoUrl = usuario.getFotoUrl();
        if (!fotoUrl.startsWith("s3://")) {
            return new byte[0];
        }
        String fullKey = fotoUrl.substring("s3://".length());
        return documentService.getFileBytes(fullKey);
    }

    public boolean usuarioPossuiVinculoComEmpresa(Integer usuarioId, String empresaId) {
        return usuarioEmpresaEstabelecimentoRepository
                .existsByUsuarioIdAndEmpresaId(usuarioId, empresaId);
    }
}
