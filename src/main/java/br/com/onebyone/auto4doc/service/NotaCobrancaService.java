package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.config.AwsS3Config;
import br.com.onebyone.auto4doc.db.entity.MensagemEntity;
import br.com.onebyone.auto4doc.db.entity.NotaCobrancaEntity;
import br.com.onebyone.auto4doc.db.entity.NotaCobrancaHistoricoEntity;
import br.com.onebyone.auto4doc.db.entity.NotaCobrancaItemEntity;
import br.com.onebyone.auto4doc.db.entity.UploadEntity;
import br.com.onebyone.auto4doc.db.model.UpdateNotaCobrancaDTO;
import br.com.onebyone.auto4doc.db.model.UploadStatus;
import br.com.onebyone.auto4doc.db.repository.NotaCobrancaFilter;
import br.com.onebyone.auto4doc.db.repository.NotaCobrancaItemRepository;
import br.com.onebyone.auto4doc.db.repository.NotaCobrancaRepository;
import br.com.onebyone.auto4doc.model.NotaCobrancaDTO;
import br.com.onebyone.auto4doc.model.NotaCobrancaResponseDTO;
import br.com.onebyone.auto4doc.model.OrigemHistorico;
import br.com.onebyone.auto4doc.model.transformation.NotaCobrancaEntityToNotaCobrancaDTO;
import br.com.onebyone.auto4doc.model.transformation.NotaCobrancaEntityToNotaCobrancaResponseDTO;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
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
public class NotaCobrancaService {
    private final NotaCobrancaEntityToNotaCobrancaResponseDTO responseTransformer =
            new NotaCobrancaEntityToNotaCobrancaResponseDTO();
    private final NotaCobrancaRepository notaCobrancaRepository;
    private final NotaCobrancaItemRepository notaCobrancaItemRepository;
    private final NotaCobrancaHistoricoService notaCobrancaHistoricoService;
    private final DocumentService documentService;
    private final AwsS3Config awsS3Config;
    private final UploadService uploadService;
    private final MensagemService mensagemService;
    private final HistoricoOrigemResolver historicoOrigemResolver;

    public NotaCobrancaService(NotaCobrancaRepository notaCobrancaRepository,
                               NotaCobrancaItemRepository notaCobrancaItemRepository,
                               NotaCobrancaHistoricoService notaCobrancaHistoricoService,
                               DocumentService documentService,
                               AwsS3Config awsS3Config,
                               UploadService uploadService,
                               MensagemService mensagemService,
                               HistoricoOrigemResolver historicoOrigemResolver) {
        this.notaCobrancaRepository = notaCobrancaRepository;
        this.notaCobrancaItemRepository = notaCobrancaItemRepository;
        this.notaCobrancaHistoricoService = notaCobrancaHistoricoService;
        this.documentService = documentService;
        this.awsS3Config = awsS3Config;
        this.uploadService = uploadService;
        this.mensagemService = mensagemService;
        this.historicoOrigemResolver = historicoOrigemResolver;
    }

    public List<NotaCobrancaResponseDTO> search(NotaCobrancaFilter filter) {
        return notaCobrancaRepository.search(filter).stream()
                .map(responseTransformer::transform)
                .collect(Collectors.toList());
    }

    public void saveNotaCobranca(NotaCobrancaEntity entity) {
        try {
            notaCobrancaRepository.save(entity);
        } catch (Exception ex) {
            log.error(ex.getMessage());
            throw new RuntimeException(NestedExceptionUtils.getMostSpecificCause(ex).getMessage());
        }
    }

    public void saveItens(List<NotaCobrancaItemEntity> itens) {
        if (itens == null || itens.isEmpty()) {
            return;
        }
        notaCobrancaItemRepository.saveAll(itens);
    }

    public void aplicarMensagem(NotaCobrancaEntity entity, String codigoMensagem) {
        if (codigoMensagem == null || codigoMensagem.isBlank()) {
            entity.setMensagem(null);
            return;
        }
        MensagemEntity mensagemEntity = mensagemService.get(codigoMensagem);
        entity.setMensagem(mensagemEntity);
    }

    private String resolverCodigoMensagem(UpdateNotaCobrancaDTO dto) {
        if (dto.getMensagem() == null || dto.getMensagem().getCodigo() == null) {
            return null;
        }
        String codigo = dto.getMensagem().getCodigo().trim();
        if (codigo.isEmpty() || "100".equals(codigo) || "000".equals(codigo)) {
            return null;
        }
        return codigo;
    }

    public void sincronizarMensagemComUpload(NotaCobrancaEntity entity, UploadEntity upload) {
        if (upload == null) {
            return;
        }
        if (upload.getSituacao() != null) {
            entity.setStatus(upload.getSituacao());
        }
        entity.setMensagem(upload.getMensagem());
    }

    public void saveNotaCobrancaHistorico(Long notaId, String historico, String origem, LocalDateTime dhHistorico) {
        saveNotaCobrancaHistorico(notaId, historico, origem, dhHistorico, null);
    }

    public void saveNotaCobrancaHistorico(Long notaId, String historico, String origem, LocalDateTime dhHistorico,
                                          Integer fornecedorOrigemId) {
        notaCobrancaHistoricoService.save(notaId, historico, origem, dhHistorico, fornecedorOrigemId);
    }

    public NotaCobrancaEntity findByUploadId(UUID id) {
        return notaCobrancaRepository.findByUploadId(id).orElseThrow(IllegalArgumentException::new);
    }

    public NotaCobrancaResponseDTO findById(Long id) {
        NotaCobrancaEntity entity = notaCobrancaRepository.findById(id).orElseThrow(IllegalArgumentException::new);
        List<NotaCobrancaItemEntity> itens = notaCobrancaItemRepository.findByNotaIdOrderByNumeroItemAsc(id);
        return responseTransformer.transform(entity, itens);
    }

    public NotaCobrancaDTO getNotaCobrancaDTO(Long id) {
        Optional<NotaCobrancaEntity> optional = notaCobrancaRepository.findById(id);
        if (optional.isEmpty()) {
            return null;
        }
        List<NotaCobrancaItemEntity> itens = notaCobrancaItemRepository.findByNotaIdOrderByNumeroItemAsc(id);
        return new NotaCobrancaEntityToNotaCobrancaDTO().transform(optional.get(), itens);
    }

    public Page<NotaCobrancaHistoricoEntity> getHistorico(Long notaId, Pageable pageable) {
        return notaCobrancaHistoricoService.findByNotaId(notaId, pageable);
    }

    public boolean updateStatus(Long id, UpdateNotaCobrancaDTO dto, String origemUsuario, Integer origemUsuarioId) {
        NotaCobrancaEntity entity = notaCobrancaRepository.findById(id).orElseThrow(IllegalArgumentException::new);
        UploadStatus statusAtual = entity.getStatus();
        String mensagemAtualCodigo = entity.getMensagem() != null ? entity.getMensagem().getCodigo() : null;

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

        entity.setStatus(novoStatus);
        aplicarMensagem(entity, novoMensagemCodigo);

        UploadEntity upload = entity.getUpload();
        if (upload != null) {
            upload.setSituacao(entity.getStatus());
            upload.setMensagem(entity.getMensagem());
            if (dto.getObservacao() != null) {
                upload.setObservacao(dto.getObservacao());
            } else if (entity.getMensagem() != null) {
                upload.setObservacao(entity.getMensagem().getCodigo() + " - " + entity.getMensagem().getDescricao());
            } else {
                upload.setObservacao(null);
            }
            uploadService.saveUploadData(upload);
        }

        saveNotaCobranca(entity);

        String origem = origemUsuario;
        Integer origemId = origemUsuarioId;
        if (StringUtils.isBlank(origem)) {
            OrigemHistorico origemHistorico = historicoOrigemResolver.resolver(null);
            origem = origemHistorico.getNome();
            origemId = origemHistorico.getUsuarioId();
        }
        String descricaoHistorico = "Alteracao de status para "
                + (entity.getStatus() != null ? entity.getStatus().getLabel() : "");
        if (entity.getMensagem() != null) {
            descricaoHistorico += " (" + entity.getMensagem().getCodigo() + ")";
        }
        saveNotaCobrancaHistorico(entity.getId(), descricaoHistorico, origem, LocalDateTime.now(), origemId);
        return true;
    }

    public File getPdfFile(Long id) {
        Optional<NotaCobrancaEntity> optional = notaCobrancaRepository.findById(id);
        if (optional.isEmpty()) {
            return null;
        }

        NotaCobrancaEntity entity = optional.get();
        String filename = UploadService.resolveNotaCobrancaPdfFilename(entity.getCaminhoPDF());
        if (filename == null || filename.isBlank()) {
            return null;
        }

        String bucketName = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.NOTA_COBRANCA_BUCKET;
        return documentService.downloadPdfFile(bucketName, filename);
    }
}
