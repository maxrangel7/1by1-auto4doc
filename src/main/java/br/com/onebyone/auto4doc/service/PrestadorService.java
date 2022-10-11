package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.db.entity.UsuarioEntity;
import br.com.onebyone.auto4doc.db.entity.UsuarioPermissaoEntity;
import br.com.onebyone.auto4doc.db.model.UsuarioPermissaoId;
import br.com.onebyone.auto4doc.db.repository.PrestadorRepository;
import br.com.onebyone.auto4doc.db.repository.UsuarioPermissaoRepository;
import br.com.onebyone.auto4doc.db.repository.UsuarioRepository;
import br.com.onebyone.auto4doc.util.ExcelFileCreator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.io.File;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
public class PrestadorService {
    private final PrestadorRepository repository;
    private final UsuarioRepository usuarioRepository;
    private final UsuarioPermissaoRepository usuarioPermissaoRepository;

    public PrestadorService(PrestadorRepository repository, UsuarioRepository usuarioRepository, UsuarioPermissaoRepository usuarioPermissaoRepository) {
        this.repository = repository;
        this.usuarioRepository = usuarioRepository;
        this.usuarioPermissaoRepository = usuarioPermissaoRepository;
    }

    public Page<PrestadorEntity> getAll(Pageable page) {
        return repository.findAll(page);
    }

    public UsuarioEntity criaUsuarioExterno(UsuarioEntity usuario) {
        usuario.setSenha(new BCryptPasswordEncoder().encode(usuario.getPassword()));
        usuario.setPerfil(10);
        usuario.setExterno(true);
        usuario.setTermoUsoAceito(true);
        usuario.setDhTermoUsoAceito(LocalDate.now());
        usuario.setPrimeiroAcesso(false);
        UsuarioEntity novoUsuario = usuarioRepository.save(usuario);

        // Add the new permission
        UsuarioPermissaoEntity usuarioPermissao =
                usuarioPermissaoRepository.save(new UsuarioPermissaoEntity(new UsuarioPermissaoId(novoUsuario.getId(), 10)));

        return usuarioRepository.findById(usuarioPermissao.getUsuarioPermissaoId().getUsuarioId()).orElse(null);
    }

    public Optional<PrestadorEntity> findByDocumento(String codigo) {
        return repository.findByDocumento(codigo);
    }

    public PrestadorEntity update(String codigo, PrestadorEntity prestador){
        return repository.findById(codigo)
                .map(record -> {
                    record.setIndUploadBloqueado(prestador.getIndUploadBloqueado());
                    return repository.save(record);
                }).orElse(null);
    }

    public File export(List<PrestadorEntity> prestadores) throws Exception {
        DateFormat dateFormat = new SimpleDateFormat("dd-MM-yyyy");
        String filename = String.format("Prestadores_%s.xlsx", dateFormat.format(new Date()));

        return new ExcelFileCreator().createFile(prestadores, filename);
    }

    public PrestadorEntity save(PrestadorEntity prestador) {
        return this.repository.save(prestador);
    }
}
