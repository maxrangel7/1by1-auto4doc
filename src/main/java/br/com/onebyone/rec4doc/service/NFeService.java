package br.com.onebyone.rec4doc.service;

import br.com.onebyone.rec4doc.db.entity.NFeEntity;
import br.com.onebyone.rec4doc.db.entity.NFeEventoEntity;
import br.com.onebyone.rec4doc.db.repository.NFeEventoRepository;
import br.com.onebyone.rec4doc.db.repository.NFeFilter;
import br.com.onebyone.rec4doc.db.repository.NFeRepository;
import br.com.onebyone.rec4doc.model.ManifestacaoRequest;
import br.com.onebyone.rec4doc.model.NFeDTO;
import br.com.onebyone.rec4doc.model.NFeEventoDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
public class NFeService {

    private static final DateTimeFormatter ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private final NFeRepository nfeRepository;
    private final NFeEventoRepository eventoRepository;
    private final DocumentService documentService;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newHttpClient();

    @Value("${dfe.nfe.base-url:}")
    private String dfeNfeBaseUrl;

    public NFeService(NFeRepository nfeRepository, NFeEventoRepository eventoRepository, DocumentService documentService) {
        this.nfeRepository = nfeRepository;
        this.eventoRepository = eventoRepository;
        this.documentService = documentService;
    }

    public Page<NFeDTO> search(NFeFilter filter, Pageable pageable) {
        Page<NFeEntity> page = nfeRepository.search(filter, pageable);
        List<NFeDTO> dtos = new ArrayList<>();
        for (NFeEntity n : page.getContent()) {
            dtos.add(toDTO(n));
        }
        return new PageImpl<>(dtos, pageable, page.getTotalElements());
    }

    public NFeEntity findById(String id) {
        return nfeRepository.findById(id).orElse(null);
    }

    public NFeDTO getNFeDTO(String id) {
        return nfeRepository.findById(id).map(this::toDTO).orElse(null);
    }

    /** XML original do S3 (documento autêntico). */
    public String getXml(String id) {
        try {
            String caminho = nfeRepository.findCaminhoXmlById(id).orElse(null);
            if (caminho == null || caminho.trim().isEmpty()) {
                return null;
            }
            return documentService.getXmlFromS3Uri(caminho.trim());
        } catch (Exception e) {
            log.warn("Falha ao obter XML original da NFe id={}: {}", id, e.getMessage());
            return null;
        }
    }

    /** Dispara a manifestação no DFE (onde está o certificado e a lib da SEFAZ). */
    public String manifestar(ManifestacaoRequest req) {
        NFeEntity nfe = null;
        if (req.getId() != null) {
            nfe = nfeRepository.findById(req.getId()).orElse(null);
        }
        if (nfe == null && req.getChave() != null) {
            nfe = nfeRepository.findByChaveNfe(req.getChave()).orElse(null);
        }
        if (nfe == null) {
            throw new IllegalArgumentException("NFe não encontrada para manifestação");
        }
        if (dfeNfeBaseUrl == null || dfeNfeBaseUrl.isBlank()) {
            throw new IllegalStateException("dfe.nfe.base-url não configurada");
        }
        try {
            Map<String, String> body = new HashMap<>();
            body.put("cnpj", nfe.getDestinatario());
            body.put("chave", nfe.getChaveNfe());
            body.put("tipo", req.getTipo());
            body.put("justificativa", req.getJustificativa());
            String json = objectMapper.writeValueAsString(body);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(dfeNfeBaseUrl + "/nfe/manifestacao"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();
            HttpResponse<String> resp = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            return resp.body();
        } catch (Exception e) {
            log.error("Erro na manifestação NFe chave={}: {}", nfe.getChaveNfe(), e.getMessage(), e);
            throw new RuntimeException("Falha ao manifestar: " + e.getMessage(), e);
        }
    }

    private NFeDTO toDTO(NFeEntity n) {
        String emitente = n.getEmitente();
        if (n.getEmitenteNome() != null && !n.getEmitenteNome().isBlank()) {
            emitente = n.getEmitente() + " - " + n.getEmitenteNome();
        }

        List<NFeEventoDTO> eventos = new ArrayList<>();
        if (n.getChaveNfe() != null) {
            for (NFeEventoEntity ev : eventoRepository.findByChaveNfeOrderByDhEventoDesc(n.getChaveNfe())) {
                eventos.add(NFeEventoDTO.builder()
                        .eventoNfe(ev.getDescricaoEvento())
                        .protocolo(ev.getProtocolo())
                        .dhAutorizacao(ev.getDhEvento() != null ? ev.getDhEvento().format(ISO) : null)
                        .build());
            }
        }

        return NFeDTO.builder()
                .id(n.getId())
                .numeroNota(n.getNumero())
                .serieNota(n.getSerie())
                .emitente(emitente)
                .destinatario(n.getDestinatario())
                .manifestacao(n.getManifestacao())
                .dhEmissao(n.getDhEmissao() != null ? n.getDhEmissao().format(ISO) : null)
                .valorItem(n.getVlrTotal() != null ? n.getVlrTotal().toPlainString() : null)
                .status(n.getStatus())
                .chaveAcesso(n.getChaveNfe())
                .eventos(eventos)
                .dhRecebimento(n.getProtocoloAutorizacaoDhRecbto() != null
                        ? n.getProtocoloAutorizacaoDhRecbto().format(ISO)
                        : (n.getDhRecepcao() != null ? n.getDhRecepcao().format(ISO) : null))
                .ccE("N")
                .integracao("S".equalsIgnoreCase(n.getIndicadorIntegrado()) ? "Sim" : "Não")
                .observacao(n.getObservacao())
                .build();
    }
}
