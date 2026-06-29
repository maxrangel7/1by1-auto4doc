package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.NotaCobrancaHistoricoEntity;
import br.com.onebyone.auto4doc.db.model.ResponseDTO;
import br.com.onebyone.auto4doc.db.model.ResponseLevel;
import br.com.onebyone.auto4doc.db.model.UpdateNotaCobrancaDTO;
import br.com.onebyone.auto4doc.db.repository.NotaCobrancaFilter;
import br.com.onebyone.auto4doc.model.NotaCobrancaDTO;
import br.com.onebyone.auto4doc.model.NotaCobrancaResponseDTO;
import br.com.onebyone.auto4doc.model.OrigemHistorico;
import br.com.onebyone.auto4doc.service.HistoricoOrigemResolver;
import br.com.onebyone.auto4doc.service.NotaCobrancaService;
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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

@Slf4j
@Api(value = "Notas de Cobranca")
@RestController
@RequestMapping(value = "/notas-cobranca")
public class NotaCobrancaController {
    private static final String RECORD_NOT_FOUND = "Nenhum registro encontrado.";
    private static final String UNEXPECTED_ERROR = "Erro nao esperado.";
    private static final String STATUS_UNCHANGED = "Nenhuma alteracao realizada (status e mensagem iguais aos atuais).";
    private final NotaCobrancaService notaCobrancaService;
    private final HistoricoOrigemResolver historicoOrigemResolver;

    public NotaCobrancaController(NotaCobrancaService notaCobrancaService,
                                    HistoricoOrigemResolver historicoOrigemResolver) {
        this.notaCobrancaService = notaCobrancaService;
        this.historicoOrigemResolver = historicoOrigemResolver;
    }

    @ApiOperation(
            value = "Consulta notas de cobrança",
            notes = "Realiza a consulta de notas de cobrança utilizando os filtros informados."
    )
    @GetMapping
    public ResponseEntity<ResponseDTO> search(NotaCobrancaFilter filter) {
        List<NotaCobrancaResponseDTO> content = notaCobrancaService.search(filter);

        if (content == null || content.isEmpty()) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message(RECORD_NOT_FOUND)
                    .build();
            return new ResponseEntity<>(response, HttpStatus.NOT_FOUND);
        }

        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.INFO)
                .content(content)
                .build();
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @ApiOperation(
            value = "Consulta nota de cobrança por ID",
            notes = "Retorna os dados de uma nota de cobrança a partir do identificador informado."
    )
    @GetMapping("/{id}")
    public ResponseEntity<ResponseDTO> getById(@PathVariable Long id) {
        try {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .content(notaCobrancaService.findById(id))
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

    @ApiOperation(
            value = "Visualiza XML da nota de cobranca",
            notes = "Retorna o conteudo XML de uma nota de cobranca especifica."
    )
    @GetMapping("/xml/{id}")
    public ResponseEntity<ByteArrayResource> viewXml(@PathVariable Long id) {
        NotaCobrancaDTO notaCobrancaDTO = notaCobrancaService.getNotaCobrancaDTO(id);
        if (notaCobrancaDTO != null) {
            String filename = "notaCobranca-" + notaCobrancaDTO.getFornecedor() + "-" + notaCobrancaDTO.getNumeroNota() + ".xml";

            ByteArrayResource resource = new ByteArrayResource(notaCobrancaDTO.asXmlString().getBytes(StandardCharsets.UTF_8));

            HttpHeaders httpHeaders = new HttpHeaders();
            httpHeaders.add("Content-Type", "application/xml; charset=utf-8");
            httpHeaders.add(HttpHeaders.CONTENT_DISPOSITION, String.format("inline;filename=\"%s\"", filename));
            httpHeaders.setCacheControl("must-revalidate, post-check=0, pre-check=0");

            return new ResponseEntity<>(resource, httpHeaders, HttpStatus.OK);
        }
        return new ResponseEntity<>(null, new HttpHeaders(), HttpStatus.NOT_FOUND);
    }

    @ApiOperation(
            value = "Visualiza PDF da nota de cobrança",
            notes = "Exibe o arquivo PDF associado à nota de cobrança informada."
    )
    @GetMapping("/view/{id}")
    public ResponseEntity<Object> viewPdf(@PathVariable Long id) {
        File file = notaCobrancaService.getPdfFile(id);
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
        log.error("PDF da nota de cobranca {} nao encontrado", id);
        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.ERROR)
                .message(RECORD_NOT_FOUND)
                .build();
        return new ResponseEntity<>(response, HttpStatus.NOT_FOUND);
    }

    @ApiOperation(
            value = "Consulta histórico da nota de cobrança",
            notes = "Retorna o histórico de alterações e eventos registrados para a nota de cobrança informada."
    )
    @GetMapping("/historico/{id}")
    public ResponseEntity<ResponseDTO> getHistorico(@PathVariable Long id, Pageable pageable) {
        try {
            notaCobrancaService.findById(id);
            Page<NotaCobrancaHistoricoEntity> historicoPage = notaCobrancaService.getHistorico(id, pageable);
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

    @ApiOperation(
            value = "Atualiza nota de cobrança",
            notes = "Atualiza o status e demais informações da nota de cobrança informada."
    )
    @PutMapping("/update/{id}")
    public ResponseEntity<ResponseDTO> update(@PathVariable Long id,
                                                @RequestBody UpdateNotaCobrancaDTO dto,
                                                Authentication authentication) {
        try {
            OrigemHistorico origem = historicoOrigemResolver.resolver(authentication);
            boolean atualizado = notaCobrancaService.updateStatus(id, dto, origem.getNome(), origem.getUsuarioId());
            NotaCobrancaResponseDTO nota = notaCobrancaService.findById(id);
            if (!atualizado) {
                ResponseDTO response = ResponseDTO.builder()
                        .level(ResponseLevel.WARNING)
                        .message(STATUS_UNCHANGED)
                        .content(nota)
                        .build();
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .message("Registro atualizado com sucesso")
                    .content(nota)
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
}
