package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.NotaCobrancaEntity;
import br.com.onebyone.auto4doc.db.entity.NotaCobrancaHistoricoEntity;
import br.com.onebyone.auto4doc.db.entity.SumarioEntity;
import br.com.onebyone.auto4doc.db.model.*;
import br.com.onebyone.auto4doc.db.repository.NotaCobrancaFilter;
import br.com.onebyone.auto4doc.model.*;
import br.com.onebyone.auto4doc.service.*;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.mail.MessagingException;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Api(value = "Nota de Cobrança")
@RestController
@CrossOrigin(origins = "*")
@RequestMapping(value = "/notaCobranca")
public class NotaCobrancaController {
    private static final String RECORD_NOT_FOUND = "Nenhum registro encontrado.";
    private static final String UNEXPECTED_ERROR = "Erro não esperado.";
    private final NotaCobrancaService notaCobrancaService;
    private final ExportProgressStore exportProgressStore;
    private final NotaCobrancaExportJobService notaCobrancaExportJobService;

    NotaCobrancaController(NotaCobrancaService notaCobrancaService, ExportProgressStore exportProgressStore, NotaCobrancaExportJobService notaCobrancaExportJobService) {
        this.notaCobrancaService = notaCobrancaService;
        this.exportProgressStore = exportProgressStore;
        this.notaCobrancaExportJobService = notaCobrancaExportJobService;
    }

    @ApiOperation(
            value = "Consulta notas de cobrança",
            notes = "Realiza uma pesquisa paginada de notas de cobrança utilizando os filtros informados."
    )
    @GetMapping()
    public ResponseEntity<ResponseDTO> search(NotaCobrancaFilter notaCobrancaFilter, Pageable pageable) {
        Optional<Page<NotaCobrancaDTO>> notaCobrancaEntities = Optional.ofNullable(notaCobrancaService.search(notaCobrancaFilter, pageable));
        if(notaCobrancaEntities.isEmpty()) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message(RECORD_NOT_FOUND)
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.INFO)
                .content(notaCobrancaEntities.get())
                .build();
        return ResponseEntity.ok(response);
    }

    @ApiOperation(
            value = "Consulta nota de cobrança por ID",
            notes = "Retorna os dados de uma nota de cobrança a partir do identificador informado."
    )
    @GetMapping("/{id}")
    public ResponseEntity<ResponseDTO> getNotaCobrancaById(@PathVariable Long id) {
        try {
            NotaCobrancaEntity notaCobranca = notaCobrancaService.findById(id); // Busca a nota no banco
            if (notaCobranca == null) {
                ResponseDTO response = ResponseDTO.builder()
                        .level(ResponseLevel.ERROR)
                        .message(RECORD_NOT_FOUND)
                        .build();
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }

            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .content(notaCobranca) // retorna o objeto NotaCobrancaEntity
                    .build();
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message(UNEXPECTED_ERROR)
                    .build();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }


    @ApiOperation(
            value = "Consulta notas de cobrança para integração",
            notes = "Retorna uma lista de notas de cobrança para integração entre sistemas nos formatos JSON ou XML."
    )
    @GetMapping("/integration/notaCobranca")
    public ResponseEntity<String> integration(
            @RequestParam(name = "xmlformat", defaultValue = "false") boolean xmlFormat,
            NotaCobrancaFilter notaCobrancaFilter) {

        NotaCobrancaDTOList notaCobrancaDTOList = notaCobrancaService.integration(notaCobrancaFilter);

        if (notaCobrancaDTOList == null || notaCobrancaDTOList.getDtoList().isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("request has empty body");
        } else {
            return ResponseEntity.ok((xmlFormat) ? notaCobrancaDTOList.asXmlString() : notaCobrancaDTOList.asJsonString());
        }
    }

    @ApiOperation(
            value = "Visualiza XML da nota de cobrança",
            notes = "Retorna o conteúdo XML de uma nota de cobrança específico."
    )
    @GetMapping("/xml/{id}")
    public ResponseEntity<ByteArrayResource> viewXml(@PathVariable Long id) {
        NotaCobrancaDTO notaCobrancaDTO = notaCobrancaService.getNotaCobrancaDTO(id);
        if (notaCobrancaDTO != null) {
            String filemame = "notaCobranca-" + notaCobrancaDTO.getFornecedor().getCpf_cnpj() + "-" + notaCobrancaDTO.getNumeroNota() + ".xml";

            ByteArrayResource resource = new ByteArrayResource(notaCobrancaDTO.asXmlString().getBytes(StandardCharsets.UTF_8));

            HttpHeaders httpHeaders = new HttpHeaders();
            httpHeaders.add("Content-Type", "application/xml; charset=utf-8");
            httpHeaders.add(HttpHeaders.CONTENT_DISPOSITION, String.format("inline;filename=\"%s\"", filemame));
            httpHeaders.setCacheControl("must-revalidate, post-check=0, pre-check=0");

            return ResponseEntity.ok().headers(httpHeaders).body(resource);
        }
        return new ResponseEntity<>(null, new HttpHeaders(), HttpStatus.NOT_FOUND);
    }

    @ApiOperation(
            value = "Baixa PDFs das notas de cobrança",
            notes = "Gera um arquivo compactado contendo os PDFs das notas de cobrança encontrados pelos filtros informados."
    )
    @GetMapping("/pdfs")
    public ResponseEntity<ByteArrayResource> downloads(NotaCobrancaFilter notaCobrancaFilter) {
        File file = notaCobrancaService.downloadNotaCobranca(notaCobrancaFilter);
        if (file != null) {
            try {
                Path path = Paths.get(file.getAbsolutePath());
                ByteArrayResource resource = new ByteArrayResource(Files.readAllBytes(path));

                HttpHeaders httpHeaders = new HttpHeaders();
                httpHeaders.add(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS, "Content-Disposition");
                httpHeaders.add(HttpHeaders.CONTENT_DISPOSITION, String.format("attachment;filename=\"%s\"", file.getName()));

                Files.deleteIfExists(file.toPath());

                return ResponseEntity.ok()
                        .contentType(MediaType.valueOf("application/zip"))
                        .headers(httpHeaders)
                        .body(resource);
            } catch (IOException | NullPointerException e) {
                return new ResponseEntity<>(null, new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
            }
        }
        return new ResponseEntity<>(null, new HttpHeaders(), HttpStatus.NOT_FOUND);
    }

    @ApiOperation(
            value = "Baixa XMLs das notas de cobrança",
            notes = "Gera um arquivo compactado contendo os XMLs das notas de cobrança encontrados pelos filtros informados."
    )
    @GetMapping("/xmls")
    public ResponseEntity<ByteArrayResource> downloadXmls(NotaCobrancaFilter notaCobrancaFilter) {
        File file = notaCobrancaService.downloadNotaCobrancaXmls(notaCobrancaFilter);
        if (file != null) {
            try {
                Path path = Paths.get(file.getAbsolutePath());
                ByteArrayResource resource = new ByteArrayResource(Files.readAllBytes(path));

                HttpHeaders httpHeaders = new HttpHeaders();
                httpHeaders.add(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS, "Content-Disposition");
                httpHeaders.add(HttpHeaders.CONTENT_DISPOSITION, String.format("attachment;filename=\"%s\"", file.getName()));

                Files.delete(file.toPath());

                return ResponseEntity.ok()
                        .contentType(MediaType.valueOf("application/zip"))
                        .headers(httpHeaders)
                        .body(resource);
            } catch (IOException | NullPointerException e) {
                return new ResponseEntity<>(null, new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
            }
        }
        return new ResponseEntity<>(null, new HttpHeaders(), HttpStatus.NOT_FOUND);
    }


    @ApiOperation(
            value = "Visualiza PDF da nota de cobrança",
            notes = "Exibe o arquivo PDF de uma nota de cobrança específico."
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

                return ResponseEntity.ok()
                        .headers(httpHeaders)
                        .body(resource);
            } catch (IOException | NullPointerException e) {
                log.error(e.getMessage());
                ResponseDTO response = ResponseDTO.builder()
                        .level(ResponseLevel.ERROR)
                        .message(UNEXPECTED_ERROR)
                        .build();
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
            }
        }
        log.error(RECORD_NOT_FOUND);
        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.ERROR)
                .message(RECORD_NOT_FOUND)
                .build();
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ApiOperation(
            value = "Visualiza PDF do histórico da nota de cobrança",
            notes = "Exibe o arquivo PDF associado ao histórico da nota de cobrança informado."
    )
    @GetMapping("/historico/view/{id}")
    public ResponseEntity<Object> viewHistoricoPdfFile(@PathVariable Long id) {
        File file = notaCobrancaService.getHistoricoPdfFile(id);
        if (file != null) {
            try {
                Path path = Paths.get(file.getAbsolutePath());
                ByteArrayResource resource = new ByteArrayResource(Files.readAllBytes(path));

                HttpHeaders httpHeaders = new HttpHeaders();
                httpHeaders.setContentType(MediaType.parseMediaType("application/pdf"));
                httpHeaders.add(HttpHeaders.CONTENT_DISPOSITION, String.format("inline;filename=\"%s\"", file.getName()));
                httpHeaders.setCacheControl("must-revalidate, post-check=0, pre-check=0");

                Files.delete(file.toPath());

                return ResponseEntity.ok()
                        .headers(httpHeaders)
                        .body(resource);
            } catch (IOException | NullPointerException e) {
                log.error(e.getMessage());
                ResponseDTO response = ResponseDTO.builder()
                        .level(ResponseLevel.ERROR)
                        .message(UNEXPECTED_ERROR)
                        .build();
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
            }
        }
        log.error(RECORD_NOT_FOUND);
        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.ERROR)
                .message(RECORD_NOT_FOUND)
                .build();
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ApiOperation(
            value = "Inicia exportação assíncrona de notas de cobrança para Excel",
            notes = "Inicia uma exportação em segundo plano e retorna o identificador do processamento para acompanhamento."
    )
    @PostMapping("/excel/export")
    public ResponseEntity<ExportJobResponseDTO> startExportExcel(@RequestBody NotaCobrancaFilter notaCobrancaFilter) {
        String jobId = UUID.randomUUID().toString();
        exportProgressStore.put(jobId, ExportJobState.running(0));
        notaCobrancaExportJobService.runExport(jobId, notaCobrancaFilter);
        return ResponseEntity.ok(ExportJobResponseDTO.builder().jobId(jobId).build());
    }

    @ApiOperation(
            value = "Baixa arquivo Excel gerado pela exportação assíncrona",
            notes = "Realiza o download do arquivo Excel após a conclusão da exportação."
    )
    @GetMapping("/excel/download/{jobId}")
    public ResponseEntity<ByteArrayResource> downloadExportExcel(@PathVariable String jobId) {
        return exportProgressStore.get(jobId)
                .filter(state -> state.getStatus() == ExportJobStatus.COMPLETED)
                .filter(state -> state.getFilePath() != null && Files.exists(state.getFilePath()))
                .map(state -> {
                    try {
                        Path path = state.getFilePath();
                        byte[] bytes = Files.readAllBytes(path);
                        String filename = state.getFilename() != null ? state.getFilename() : "notaCobranca_export.xlsx";
                        exportProgressStore.remove(jobId);
                        Files.deleteIfExists(path);
                        try {
                            Files.deleteIfExists(path.getParent());
                        } catch (IOException ignored) {
                        }
                        HttpHeaders httpHeaders = new HttpHeaders();
                        httpHeaders.add(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS, "Content-Disposition");
                        httpHeaders.add(HttpHeaders.CONTENT_DISPOSITION, "attachment;filename=\"" + filename + "\"");
                        return ResponseEntity.ok()
                                .contentType(MediaType.valueOf("application/vnd.ms-excel"))
                                .headers(httpHeaders)
                                .body(new ByteArrayResource(bytes));
                    } catch (IOException e) {
                        log.error("Failed to read export file for job {}: {}", jobId, e.getMessage());
                        return new ResponseEntity<ByteArrayResource>(null, new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
                    }
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @ApiOperation(
            value = "Exporta notas de cobrança para Excel",
            notes = "Gera e realiza o download de um arquivo Excel contendo as notas de cobrança encontrados pelos filtros informados."
    )
    @GetMapping("/excel")
    public ResponseEntity<ByteArrayResource> exportExcel(NotaCobrancaFilter notaCobrancaFilter) {
        try {
            File file = notaCobrancaService.exportExcel(notaCobrancaFilter);

            if (file != null) {
                Path path = Paths.get(file.getAbsolutePath());
                ByteArrayResource resource = new ByteArrayResource(Files.readAllBytes(path));

                HttpHeaders httpHeaders = new HttpHeaders();
                httpHeaders.add(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS, "Content-Disposition");
                httpHeaders.add(HttpHeaders.CONTENT_DISPOSITION, "attachment;filename=\"" + file.getName() + "\"");
                ResponseEntity<ByteArrayResource> responseEntity = ResponseEntity.ok()
                        .contentType(MediaType.valueOf("application/vnd.ms-excel"))
                        .headers(httpHeaders)
                        .body(resource);

                Files.delete(file.toPath());

                return responseEntity;
            }
            log.error(RECORD_NOT_FOUND);
            return new ResponseEntity<>(null, new HttpHeaders(), HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            log.error(e.getMessage());
            return new ResponseEntity<>(null, new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @ApiOperation(
            value = "Exporta notas de cobrança para CSV",
            notes = "Gera e realiza o download de um arquivo CSV contendo os notas de cobrança encontrados pelos filtros informados."
    )
    @GetMapping("/csv")
    public ResponseEntity<ByteArrayResource> exportCSV(NotaCobrancaFilter notaCobrancaFilter) {
        try {
            File file = notaCobrancaService.exportCSV(notaCobrancaFilter);

            if (file != null) {
                Path path = Paths.get(file.getAbsolutePath());
                ByteArrayResource resource = new ByteArrayResource(Files.readAllBytes(path));

                HttpHeaders httpHeaders = new HttpHeaders();
                httpHeaders.add(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS, "Content-Disposition");
                httpHeaders.add(HttpHeaders.CONTENT_DISPOSITION, "attachment;filename=\"" + file.getName() + "\"");
                ResponseEntity<ByteArrayResource> responseEntity = ResponseEntity.ok()
                        .contentType(MediaType.valueOf("application/csv"))
                        .headers(httpHeaders)
                        .body(resource);

                Files.delete(file.toPath());

                return responseEntity;
            }
            log.error(RECORD_NOT_FOUND);
            return new ResponseEntity<>(null, new HttpHeaders(), HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            log.error(e.getMessage());
            return new ResponseEntity<>(null, new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @ApiOperation(
            value = "Consulta resumo de notas de cobrança",
            notes = "Retorna um resumo consolidado da quantidade de notas de cobrança por período, empresa e estabelecimento."
    )
    @GetMapping("/sumario")
    public ResponseEntity<ResponseDTO> apuracao(
            EmpresaFilter empresaFilter,
            @PageableDefault(sort = {"status"}, direction = Sort.Direction.ASC) Pageable pageable) {
        Page<SumarioEntity> sumarioEntityPage = notaCobrancaService.apuracao(empresaFilter, pageable);

        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.INFO)
                .content(sumarioEntityPage)
                .build();
        return ResponseEntity.ok(response);
    }

    @ApiOperation(
            value = "Exporta resumo de notas de cobrança para Excel",
            notes = "Gera um arquivo Excel contendo o resumo consolidado das notas de cobrança."
    )
    @GetMapping("/sumario/excel")
    public ResponseEntity<ByteArrayResource> exportApuracaoExcel(EmpresaFilter empresaFilter) {
        try {
            File file = notaCobrancaService.exportApuracaoExcel(empresaFilter);

            if (file != null) {
                Path path = Paths.get(file.getAbsolutePath());
                ByteArrayResource resource = new ByteArrayResource(Files.readAllBytes(path));

                HttpHeaders httpHeaders = new HttpHeaders();
                httpHeaders.add(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS, "Content-Disposition");
                httpHeaders.add(HttpHeaders.CONTENT_DISPOSITION, "attachment;filename=\"" + file.getName() + "\"");
                ResponseEntity<ByteArrayResource> responseEntity = ResponseEntity.ok()
                        .contentType(MediaType.valueOf("application/vnd.ms-excel"))
                        .headers(httpHeaders)
                        .body(resource);

                Files.delete(file.toPath());

                return responseEntity;
            }
            log.info(RECORD_NOT_FOUND);
            return new ResponseEntity<>(null, new HttpHeaders(), HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            log.error(e.getMessage());
            return new ResponseEntity<>(null, new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @ApiOperation(
            value = "Atualiza nota de cobrança",
            notes = "Atualiza as informações de uma nota de cobrança específico."
    )
    @PutMapping("/update/{id}")
    public ResponseEntity<ResponseDTO> updateNotaCobranca(@PathVariable Long id, @RequestBody UpdateNotaCobrancaDTO dto) {
        try {
            NotaCobrancaEntity notaCobranca = this.notaCobrancaService.findById(id);
            this.notaCobrancaService.updateStatus(notaCobranca, dto);
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .message("Registro atualizado com sucesso")
                    .content(notaCobranca)
                    .build();
            return ResponseEntity.ok(response);
        } catch(IllegalArgumentException | MessagingException e) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message(RECORD_NOT_FOUND)
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
    }

    @ApiOperation(
            value = "Atualiza status de notas de cobrança por planilha",
            notes = "Processa uma planilha e realiza a atualização em lote dos status das notas de cobrança."
    )
    @PostMapping("/status")
    public ResponseEntity<ResponseDTO> upload(@RequestParam("file") MultipartFile fileToUpload, Authentication authentication) {
        String userEmail = authentication.getName();
        boolean result = notaCobrancaService.updateStatusByWorksheet(fileToUpload, userEmail);
        if(result) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .message("Alteração de status da nota de cobrança realizada com sucesso!")
                    .build();
            return ResponseEntity.ok(response);
        } else {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Erro na Alteração de status da nota de cobrança.")
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
    }

    @ApiOperation(
            value = "Confirma download de notas de cobrança integrados",
            notes = "Confirma o download das notas de cobrança retornados pela integração e atualiza o indicador de processamento."
    )
    @PutMapping("/integration/notaCobranca/confirmDownload")
    public ResponseEntity<ConfirmDataResponse> confirmDownload(@RequestBody ConfirmDataRequest confirmDataRequest) {
        ConfirmDataResponse confirmDataResponse = new ConfirmDataResponse();
        List<ConfirmDataContent> contentList = confirmDataRequest.getConfirmDataContent();

        if ((contentList == null) || contentList.isEmpty()) {
            confirmDataResponse.setSuccess(false);
            confirmDataResponse.setErrorMessage("request has empty body");
            return ResponseEntity.badRequest().body(confirmDataResponse);
        } else {
            for (ConfirmDataContent content : contentList) {
                notaCobrancaService.confirmDownload(content.getDownloadedInvoiceId());
            }
            confirmDataResponse.setSuccess(true);

            return ResponseEntity.ok(confirmDataResponse);
        }
    }

    @ApiOperation(
            value = "Consulta histórico da nota de cobrança",
            notes = "Retorna o histórico de alterações e eventos de uma nota de cobrança específico."
    )
    @GetMapping("/historico/{id}")
    public ResponseEntity<ResponseDTO> getHistorico(@PathVariable Long id, Pageable pageable) {
        try {
            Page<NotaCobrancaHistoricoEntity> notaCobrancaHistoricoEntityPage = this.notaCobrancaService.getHistorico(id, pageable);
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .message("Pesquisa realizada com sucesso")
                    .content(notaCobrancaHistoricoEntityPage)
                    .build();
            return ResponseEntity.ok(response);
        } catch(IllegalArgumentException e) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message(RECORD_NOT_FOUND)
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
    }
}
