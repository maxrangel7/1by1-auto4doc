package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.FaturaEntity;
import br.com.onebyone.auto4doc.db.entity.FaturaHistoricoEntity;
import br.com.onebyone.auto4doc.db.entity.UsuarioEntity;
import br.com.onebyone.auto4doc.db.model.ResponseDTO;
import br.com.onebyone.auto4doc.db.model.ResponseLevel;
import br.com.onebyone.auto4doc.db.model.UpdateFaturaDTO;
import br.com.onebyone.auto4doc.db.repository.FaturaFilter;
import br.com.onebyone.auto4doc.model.FaturaResponseDTO;
import br.com.onebyone.auto4doc.service.FaturaService;
import br.com.onebyone.auto4doc.service.UsuarioService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Api(value = "Faturas")
@RestController
@CrossOrigin(origins = "*")
@RequestMapping(value = "/faturas")
public class FaturaController {
    private static final String RECORD_NOT_FOUND = "Nenhum registro encontrado.";
    private static final String UNEXPECTED_ERROR = "Erro não esperado.";
    private static final String STATUS_UNCHANGED = "Nenhuma alteracao realizada (status e mensagem iguais aos atuais).";
    private final FaturaService faturaService;
    private final UsuarioService usuarioService;

    public FaturaController(FaturaService faturaService, UsuarioService usuarioService) {
        this.faturaService = faturaService;
        this.usuarioService = usuarioService;
    }

    @ApiOperation(value = "Retorna faturas")
    @GetMapping
    public ResponseEntity<ResponseDTO> search(FaturaFilter faturaFilter) {
        List<FaturaEntity> faturas = faturaService.search(faturaFilter);

        if (faturas == null || faturas.isEmpty()) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message(RECORD_NOT_FOUND)
                    .build();
            return new ResponseEntity<>(response, HttpStatus.NOT_FOUND);
        }

        List<FaturaResponseDTO> content = faturas.stream()
                .map(this::toResponseDTO)
                .collect(Collectors.toList());

        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.INFO)
                .content(content)
                .build();
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @ApiOperation(value = "Retorna uma fatura pelo ID")
    @GetMapping("/{id}")
    public ResponseEntity<ResponseDTO> getFaturaById(@PathVariable Long id) {
        try {
            FaturaEntity fatura = faturaService.findById(id);
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .content(toResponseDTO(fatura))
                    .build();
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (IllegalArgumentException e) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message(RECORD_NOT_FOUND)
                    .build();
            return new ResponseEntity<>(response, HttpStatus.NOT_FOUND);
        }
    }

    @ApiOperation(value = "Visualizar arquivo pdf da fatura")
    @GetMapping("/view/{id}")
    public ResponseEntity<Object> viewPdf(@PathVariable Long id) {
        File file = faturaService.getPdfFile(id);
        if (file != null) {
            try {
                Path path = Paths.get(file.getAbsolutePath());
                ByteArrayResource resource = new ByteArrayResource(Files.readAllBytes(path));

                HttpHeaders httpHeaders = new HttpHeaders();
                httpHeaders.setContentType(MediaType.parseMediaType("application/pdf"));
                httpHeaders.add(HttpHeaders.CONTENT_DISPOSITION, String.format("inline;filename=\"%s\"", file.getName()));
                httpHeaders.setCacheControl("must-revalidate, post-check=0, pre-check=0");

                Files.delete(file.toPath());

                return new ResponseEntity<>(resource, httpHeaders, HttpStatus.OK);
            } catch (IOException | NullPointerException e) {
                log.error(e.getMessage());
                ResponseDTO response = ResponseDTO.builder()
                        .level(ResponseLevel.ERROR)
                        .message(UNEXPECTED_ERROR)
                        .build();
                return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
            }
        }
        log.error("PDF da fatura {} não encontrado", id);
        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.ERROR)
                .message(RECORD_NOT_FOUND)
                .build();
        return new ResponseEntity<>(response, HttpStatus.NOT_FOUND);
    }

    @ApiOperation(value = "Retornar o historico da fatura")
    @GetMapping("/historico/{id}")
    public ResponseEntity<ResponseDTO> getHistorico(@PathVariable Long id, Pageable pageable) {
        try {
            faturaService.findById(id);
            Page<FaturaHistoricoEntity> historicoPage = faturaService.getHistorico(id, pageable);
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .message("Pesquisa realizada com sucesso")
                    .content(historicoPage)
                    .build();
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (IllegalArgumentException e) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message(RECORD_NOT_FOUND)
                    .build();
            return new ResponseEntity<>(response, HttpStatus.NOT_FOUND);
        }
    }

    @ApiOperation(value = "Atualizar fatura")
    @PutMapping("/update/{id}")
    public ResponseEntity<ResponseDTO> updateFatura(@PathVariable Long id,
                                                    @RequestBody UpdateFaturaDTO dto,
                                                    Authentication authentication) {
        try {
            FaturaEntity fatura = faturaService.findById(id);
            OrigemHistorico origem = resolverOrigemHistorico(authentication);
            boolean atualizado = faturaService.updateStatus(fatura, dto, origem.nome(), origem.usuarioId());
            if (!atualizado) {
                ResponseDTO response = ResponseDTO.builder()
                        .level(ResponseLevel.WARNING)
                        .message(STATUS_UNCHANGED)
                        .content(toResponseDTO(fatura))
                        .build();
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .message("Registro atualizado com sucesso")
                    .content(toResponseDTO(fatura))
                    .build();
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (IllegalArgumentException e) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message(RECORD_NOT_FOUND)
                    .build();
            return new ResponseEntity<>(response, HttpStatus.NOT_FOUND);
        }
    }

    private OrigemHistorico resolverOrigemHistorico(Authentication authentication) {
        if (authentication == null || authentication.getName() == null || authentication.getName().isBlank()) {
            return new OrigemHistorico("Sistema", null);
        }
        UsuarioEntity usuario = usuarioService.findByEmail(authentication.getName());
        if (usuario != null) {
            String nome = usuario.getNome() != null && !usuario.getNome().isBlank()
                    ? usuario.getNome()
                    : authentication.getName();
            return new OrigemHistorico(nome, usuario.getId());
        }
        return new OrigemHistorico(authentication.getName(), null);
    }

    private record OrigemHistorico(String nome, Integer usuarioId) {
    }

    private FaturaResponseDTO toResponseDTO(FaturaEntity faturaEntity) {
        return FaturaResponseDTO.builder()
                .id(faturaEntity.getId())
                .uploadId(faturaEntity.getUpload() != null ? faturaEntity.getUpload().getId() : null)
                .fornecedor(faturaEntity.getFornecedor())
                .cliente(faturaEntity.getEstabelecimento())
                .numeroFatura(faturaEntity.getNumeroFatura())
                .dataEmissao(faturaEntity.getDataEmissao())
                .dataVencimento(faturaEntity.getDataVencimento())
                .valorTotal(faturaEntity.getValorTotal())
                .status(faturaEntity.getStatus() != null ? faturaEntity.getStatus().name() : null)
                .caminhoPDF(faturaEntity.getCaminhoPDF())
                .protocoloRecepcao(faturaEntity.getProtocoloRecepcao())
                .codigoMensagem(faturaEntity.getMensagem() != null ? faturaEntity.getMensagem().getCodigo() : null)
                .descricaoMensagem(faturaEntity.getMensagem() != null ? faturaEntity.getMensagem().getDescricao() : null)
                .build();
    }
}
