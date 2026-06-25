package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.NotaDebitoEntity;
import br.com.onebyone.auto4doc.db.entity.NotaDebitoHistoricoEntity;
import br.com.onebyone.auto4doc.db.entity.SumarioEntity;
import br.com.onebyone.auto4doc.db.model.*;
import br.com.onebyone.auto4doc.db.repository.NotaDebitoFilter;
import br.com.onebyone.auto4doc.model.*;
import br.com.onebyone.auto4doc.service.ExportProgressStore;
import br.com.onebyone.auto4doc.service.NotaDebitoExportJobService;
import br.com.onebyone.auto4doc.service.NotaDebitoService;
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
@Api(value = "NotaDebito")
@RestController
@CrossOrigin(origins = "*")
@RequestMapping(value = "/notaDebito")
public class NotaDebitoController {
    private static final String RECORD_NOT_FOUND = "Nenhum registro encontrado.";
    private static final String UNEXPECTED_ERROR = "Erro não esperado.";
    private final NotaDebitoService notaDebitoService;
    private final ExportProgressStore exportProgressStore;
    private final NotaDebitoExportJobService notaDebitoExportJobService;

    NotaDebitoController(NotaDebitoService notaDebitoService, ExportProgressStore exportProgressStore, NotaDebitoExportJobService notaDebitoExportJobService) {
        this.notaDebitoService = notaDebitoService;
        this.exportProgressStore = exportProgressStore;
        this.notaDebitoExportJobService = notaDebitoExportJobService;
    }


    @ApiOperation(
            value = "Consulta notas de débito",
            notes = "Realiza uma pesquisa paginada de notas de débito utilizando os filtros informados."
    )
    @GetMapping()
    public ResponseEntity<ResponseDTO> search(NotaDebitoFilter notaDebitoFilter, Pageable pageable) {
        Optional<Page<NotaDebitoDTO>> notaDebitoEntities = Optional.ofNullable(notaDebitoService.search(notaDebitoFilter, pageable));
        if(notaDebitoEntities.isEmpty()) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message(RECORD_NOT_FOUND)
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.INFO)
                .content(notaDebitoEntities.get())
                .build();
        return ResponseEntity.ok(response);
    }

    @ApiOperation(
            value = "Consulta nota de débito por ID",
            notes = "Retorna os dados de uma nota de débito a partir do identificador informado."
    )
    @GetMapping("/{id}")
    public ResponseEntity<ResponseDTO> getNotaDebitoById(@PathVariable Long id) {
        try {
            NotaDebitoEntity notaDebito = notaDebitoService.findById(id); // Busca a nota no banco
            if (notaDebito == null) {
                ResponseDTO response = ResponseDTO.builder()
                        .level(ResponseLevel.ERROR)
                        .message(RECORD_NOT_FOUND)
                        .build();
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }

            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .content(notaDebito) // retorna o objeto NotaDebitoEntity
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
            value = "Consulta nota de débito para integração",
            notes = "Retorna uma lista de notas de débito para integração entre sistemas nos formatos JSON ou XML."
    )
    @GetMapping("/integration/notaDebito")
    public ResponseEntity<String> integration(
            @RequestParam(name = "xmlformat", defaultValue = "false") boolean xmlFormat,
            NotaDebitoFilter notaDebitoFilter) {

        NotaDebitoDTOList notaDebitoDTOList = notaDebitoService.integration(notaDebitoFilter);

        if (notaDebitoDTOList == null || notaDebitoDTOList.getDtoList().isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("request has empty body");
        } else {
            return ResponseEntity.ok((xmlFormat) ? notaDebitoDTOList.asXmlString() : notaDebitoDTOList.asJsonString());
        }
    }

    @ApiOperation(
            value = "Visualiza XML da nota de débito",
            notes = "Retorna o conteúdo XML de uma nota de débito."
    )
    @GetMapping("/xml/{id}")
    public ResponseEntity<ByteArrayResource> viewXml(@PathVariable Long id) {
        NotaDebitoDTO notaDebitoDTO = notaDebitoService.getNotaDebitoDTO(id);
        if (notaDebitoDTO != null) {
            String filemame = "notaDebito-" + notaDebitoDTO.getFornecedor().getCpf_cnpj() + "-" + notaDebitoDTO.getNumero() + ".xml";

            ByteArrayResource resource = new ByteArrayResource(notaDebitoDTO.asXmlString().getBytes(StandardCharsets.UTF_8));

            HttpHeaders httpHeaders = new HttpHeaders();
            httpHeaders.add("Content-Type", "application/xml; charset=utf-8");
            httpHeaders.add(HttpHeaders.CONTENT_DISPOSITION, String.format("inline;filename=\"%s\"", filemame));
            httpHeaders.setCacheControl("must-revalidate, post-check=0, pre-check=0");

            return ResponseEntity.ok().headers(httpHeaders).body(resource);
        }
        return new ResponseEntity<>(null, new HttpHeaders(), HttpStatus.NOT_FOUND);
    }

    @ApiOperation(
            value = "Baixa PDFs das notas de débito",
            notes = "Gera um arquivo compactado contendo os PDFs das notas de débito encontradas pelos filtros informados."
    )
    @GetMapping("/pdfs")
    public ResponseEntity<ByteArrayResource> downloads(NotaDebitoFilter notaDebitoFilter) {
        File file = notaDebitoService.downloadNotaDebito(notaDebitoFilter);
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
            value = "Baixa XMLs das notas de débito",
            notes = "Gera um arquivo compactado contendo os XMLs das notas de débito encontradas pelos filtros informados."
    )
    @GetMapping("/xmls")
    public ResponseEntity<ByteArrayResource> downloadXmls(NotaDebitoFilter notaDebitoFilter) {
        File file = notaDebitoService.downloadNotaDebitoXmls(notaDebitoFilter);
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
            value = "Visualiza PDF da nota de débito",
            notes = "Exibe o arquivo PDF associado à nota de débito informada."
    )
    @GetMapping("/view/{id}")
    public ResponseEntity<Object> viewPdf(@PathVariable Long id) {
        File file = notaDebitoService.getPdfFile(id);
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
            value = "Visualiza PDF do histórico da nota de débito",
            notes = "Exibe o arquivo PDF associado ao histórico da nota de débito informada."
    )
    @GetMapping("/historico/view/{id}")
    public ResponseEntity<Object> viewHistoricoPdfFile(@PathVariable Long id) {
        File file = notaDebitoService.getHistoricoPdfFile(id);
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
            value = "Inicia exportação assíncrona de nota de débito para Excel",
            notes = "Inicia uma exportação em segundo plano e retorna o identificador do processamento para acompanhamento."
    )
    @PostMapping("/excel/export")
    public ResponseEntity<ExportJobResponseDTO> startExportExcel(@RequestBody NotaDebitoFilter notaDebitoFilter) {
        String jobId = UUID.randomUUID().toString();
        exportProgressStore.put(jobId, ExportJobState.running(0));
        notaDebitoExportJobService.runExport(jobId, notaDebitoFilter);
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
                        String filename = state.getFilename() != null ? state.getFilename() : "notaDebito_export.xlsx";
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
            value = "Exporta nota de débito para Excel",
            notes = "Gera e realiza o download de um arquivo Excel contendo as notas de débito encontradas pelos filtros informados."
    )
    @GetMapping("/excel")
    public ResponseEntity<ByteArrayResource> exportExcel(NotaDebitoFilter notaDebitoFilter) {
        try {
            File file = notaDebitoService.exportExcel(notaDebitoFilter);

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
            value = "Exporta nota de débito para CSV",
            notes = "Gera e realiza o download de um arquivo CSV contendo as notas de débito encontradas pelos filtros informados."
    )
    @GetMapping("/csv")
    public ResponseEntity<ByteArrayResource> exportCSV(NotaDebitoFilter notaDebitoFilter) {
        try {
            File file = notaDebitoService.exportCSV(notaDebitoFilter);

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
            value = "Consulta resumo de nota de débito",
            notes = "Retorna um resumo consolidado da quantidade de nota de débito por período, empresa e estabelecimento."
    )
    @GetMapping("/sumario")
    public ResponseEntity<ResponseDTO> apuracao(
            EmpresaFilter empresaFilter,
            @PageableDefault(sort = {"status"}, direction = Sort.Direction.ASC) Pageable pageable) {
        Page<SumarioEntity> sumarioEntityPage = notaDebitoService.apuracao(empresaFilter, pageable);

        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.INFO)
                .content(sumarioEntityPage)
                .build();
        return ResponseEntity.ok(response);
    }

    @ApiOperation(
            value = "Exporta resumo de nota de débito para Excel",
            notes = "Gera um arquivo Excel contendo o resumo consolidado das notas de débito."
    )
    @GetMapping("/sumario/excel")
    public ResponseEntity<ByteArrayResource> exportApuracaoExcel(EmpresaFilter empresaFilter) {
        try {
            File file = notaDebitoService.exportApuracaoExcel(empresaFilter);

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
            value = "Atualiza nota de débito",
            notes = "Atualiza as informações e o status da nota de débito informada."
    )
    @PutMapping("/update/{id}")
    public ResponseEntity<ResponseDTO> updateNotaDebito(@PathVariable Long id, @RequestBody UpdateNotaDebitoDTO dto) {
        try {
            NotaDebitoEntity notaDebito = this.notaDebitoService.findById(id);
            this.notaDebitoService.updateStatus(notaDebito, dto);
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .message("Registro atualizado com sucesso")
                    .content(notaDebito)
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
            value = "Atualiza status de nota de débito por planilha",
            notes = "Processa uma planilha e realiza a atualização em lote dos status das notas de débito."
    )
    @PostMapping("/status")
    public ResponseEntity<ResponseDTO> upload(@RequestParam("file") MultipartFile fileToUpload, Authentication authentication) {
        String userEmail = authentication.getName();
        boolean result = notaDebitoService.updateStatusByWorksheet(fileToUpload, userEmail);
        if(result) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .message("Alteração de status da nota de debito realizada com sucesso!")
                    .build();
            return ResponseEntity.ok(response);
        } else {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Erro na Alteração de status da nota de debito.")
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
    }

    @ApiOperation(
            value = "Confirma download de nota de débito integradas",
            notes = "Confirma o download das notas de débito retornadas pela integração e atualiza o indicador de processamento."
    )
    @PutMapping("/integration/notaDebito/confirmDownload")
    public ResponseEntity<ConfirmDataResponse> confirmDownload(@RequestBody ConfirmDataRequest confirmDataRequest) {
        ConfirmDataResponse confirmDataResponse = new ConfirmDataResponse();
        List<ConfirmDataContent> contentList = confirmDataRequest.getConfirmDataContent();

        if ((contentList == null) || contentList.isEmpty()) {
            confirmDataResponse.setSuccess(false);
            confirmDataResponse.setErrorMessage("request has empty body");
            return ResponseEntity.badRequest().body(confirmDataResponse);
        } else {
            for (ConfirmDataContent content : contentList) {
                notaDebitoService.confirmDownload(content.getDownloadedInvoiceId());
            }
            confirmDataResponse.setSuccess(true);

            return ResponseEntity.ok(confirmDataResponse);
        }
    }

    @ApiOperation(
            value = "Consulta histórico da nota de débito",
            notes = "Retorna o histórico de alterações e eventos registrados para a nota de débito informada."
    )
    @GetMapping("/historico/{id}")
    public ResponseEntity<ResponseDTO> getHistorico(@PathVariable Long id, Pageable pageable) {
        try {
            Page<NotaDebitoHistoricoEntity> notaDebitoHistoricoEntityPage = this.notaDebitoService.getHistorico(id, pageable);
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .message("Pequisa realizada com sucesso")
                    .content(notaDebitoHistoricoEntityPage)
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
