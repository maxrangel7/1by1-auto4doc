package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.config.AwsS3Config;
import br.com.onebyone.auto4doc.db.entity.FaturaEntity;
import br.com.onebyone.auto4doc.db.entity.FaturaHistoricoEntity;
import br.com.onebyone.auto4doc.db.entity.MensagemEntity;
import br.com.onebyone.auto4doc.db.entity.UploadEntity;
import br.com.onebyone.auto4doc.db.model.UpdateFaturaDTO;
import br.com.onebyone.auto4doc.db.model.UploadStatus;
import br.com.onebyone.auto4doc.db.repository.FaturaFilter;
import br.com.onebyone.auto4doc.db.repository.FaturaRepository;
import br.com.onebyone.auto4doc.model.FaturaDTO;
import br.com.onebyone.auto4doc.model.FaturaResponseDTO;
import br.com.onebyone.auto4doc.model.transformation.FaturaEntityToFaturaDTO;
import br.com.onebyone.auto4doc.model.transformation.FaturaEntityToFaturaResponseDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.io.File;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
public class FaturaService {
    private final FaturaEntityToFaturaResponseDTO faturaResponseTransformer = new FaturaEntityToFaturaResponseDTO();
    private final FaturaRepository faturaRepository;
    private final FaturaHistoricoService faturaHistoricoService;
    private final DocumentService documentService;
    private final AwsS3Config awsS3Config;
    private final UploadService uploadService;
    private final MensagemService mensagemService;

    public FaturaService(FaturaRepository faturaRepository,
                         FaturaHistoricoService faturaHistoricoService,
                         DocumentService documentService,
                         AwsS3Config awsS3Config,
                         UploadService uploadService,
                         MensagemService mensagemService) {
        this.faturaRepository = faturaRepository;
        this.faturaHistoricoService = faturaHistoricoService;
        this.documentService = documentService;
        this.awsS3Config = awsS3Config;
        this.uploadService = uploadService;
        this.mensagemService = mensagemService;
    }

    public List<FaturaResponseDTO> search(FaturaFilter faturaFilter) {
        return faturaRepository.search(faturaFilter).stream()
                .map(faturaResponseTransformer::transform)
                .collect(Collectors.toList());
    }

    public void saveFatura(FaturaEntity faturaEntity) {
        try {
            faturaRepository.save(faturaEntity);
        } catch (Exception ex) {
            log.error(ex.getMessage());
            throw new RuntimeException(NestedExceptionUtils.getMostSpecificCause(ex).getMessage());
        }
    }

    public void aplicarMensagem(FaturaEntity faturaEntity, String codigoMensagem) {
        if (codigoMensagem == null || codigoMensagem.isBlank()) {
            faturaEntity.setMensagem(null);
            return;
        }
        MensagemEntity mensagemEntity = mensagemService.get(codigoMensagem);
        faturaEntity.setMensagem(mensagemEntity);
    }

    private String resolverCodigoMensagem(UpdateFaturaDTO dto) {
        if (dto.getMensagem() == null || dto.getMensagem().getCodigo() == null) {
            return null;
        }
        String codigo = dto.getMensagem().getCodigo().trim();
        if (codigo.isEmpty() || "100".equals(codigo) || "000".equals(codigo)) {
            return null;
        }
        return codigo;
    }

    public void sincronizarMensagemComUpload(FaturaEntity faturaEntity, UploadEntity upload) {
        if (upload == null) {
            return;
        }
        if (upload.getSituacao() != null) {
            faturaEntity.setStatus(upload.getSituacao());
        }
        faturaEntity.setMensagem(upload.getMensagem());
    }

    public void saveFaturaHistorico(Long faturaId, String historico, String origem, LocalDateTime dhHistorico) {
        saveFaturaHistorico(faturaId, historico, origem, dhHistorico, null);
    }

    public void saveFaturaHistorico(Long faturaId, String historico, String origem, LocalDateTime dhHistorico,
                                    Integer fornecedorOrigemId) {
        faturaHistoricoService.save(faturaId, historico, origem, dhHistorico, fornecedorOrigemId);
    }

    public Optional<FaturaHistoricoEntity> findHistoricoById(Long historicoId) {
        return faturaHistoricoService.findById(historicoId);
    }

    public FaturaEntity findByUploadId(UUID id) {
        return faturaRepository.findByUploadId(id).orElseThrow(IllegalArgumentException::new);
    }

    public FaturaResponseDTO findById(Long id) {
        FaturaEntity entity = faturaRepository.findById(id).orElseThrow(IllegalArgumentException::new);
        return faturaResponseTransformer.transform(entity);
    }

    public FaturaDTO getFaturaDTO(Long id) {
        FaturaDTO result = null;
        Optional<FaturaEntity> faturaEntityOptional = faturaRepository.findById(id);
        if (faturaEntityOptional.isPresent()) {
            result = new FaturaEntityToFaturaDTO().transform(faturaEntityOptional.get());
        }
        return result;
    }

    public Page<FaturaHistoricoEntity> getHistorico(Long faturaId, Pageable pageable) {
        return faturaHistoricoService.findByFaturaId(faturaId, pageable);
    }

    public boolean updateStatus(Long id, UpdateFaturaDTO dto, String origemUsuario, Integer origemUsuarioId) {
        FaturaEntity faturaEntity = faturaRepository.findById(id).orElseThrow(IllegalArgumentException::new);
        UploadStatus statusAtual = faturaEntity.getStatus();
        String mensagemAtualCodigo = faturaEntity.getMensagem() != null ? faturaEntity.getMensagem().getCodigo() : null;

        UploadStatus novoStatus = dto.getStatus() != null
                ? UploadStatus.valueOf(dto.getStatus())
                : statusAtual;
        String novoMensagemCodigo = resolverCodigoMensagem(dto);

        boolean statusIgual = Objects.equals(statusAtual, novoStatus);
        boolean mensagemIgual = Objects.equals(
                mensagemAtualCodigo != null ? mensagemAtualCodigo : "",
                novoMensagemCodigo != null ? novoMensagemCodigo : ""
        );
        if (statusIgual && mensagemIgual) {
            return false;
        }

        faturaEntity.setStatus(novoStatus);
        aplicarMensagem(faturaEntity, novoMensagemCodigo);

        UploadEntity upload = faturaEntity.getUpload();
        if (upload != null) {
            upload.setSituacao(faturaEntity.getStatus());
            upload.setMensagem(faturaEntity.getMensagem());
            if (dto.getObservacao() != null) {
                upload.setObservacao(dto.getObservacao());
            } else if (faturaEntity.getMensagem() != null) {
                upload.setObservacao(faturaEntity.getMensagem().getCodigo() + " - " + faturaEntity.getMensagem().getDescricao());
            } else {
                upload.setObservacao(null);
            }
            uploadService.saveUploadData(upload);
        }

        saveFatura(faturaEntity);

        String origem = origemUsuario != null && !origemUsuario.isBlank() ? origemUsuario : "Sistema";
        String descricaoHistorico = "Alteração de status para "
                + (faturaEntity.getStatus() != null ? faturaEntity.getStatus().getLabel() : "");
        if (faturaEntity.getMensagem() != null) {
            descricaoHistorico += " (" + faturaEntity.getMensagem().getCodigo() + ")";
        }
        saveFaturaHistorico(faturaEntity.getId(), descricaoHistorico, origem, LocalDateTime.now(), origemUsuarioId);
        return true;
    }

    public File getPdfFile(Long id) {
        Optional<FaturaEntity> faturaOptional = faturaRepository.findById(id);
        if (faturaOptional.isEmpty()) {
            return null;
        }

        FaturaEntity fatura = faturaOptional.get();
        String filename = UploadService.resolveFaturaPdfFilename(fatura.getCaminhoPDF());
        if (filename == null || filename.isBlank()) {
            return null;
        }

        String bucketName = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.FATURA_BUCKET;
        return documentService.downloadPdfFile(bucketName, filename);
    }
}
