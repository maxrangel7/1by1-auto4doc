package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.BoletoEntity;
import br.com.onebyone.auto4doc.db.entity.BoletoHistoricoEntity;
import br.com.onebyone.auto4doc.db.entity.SumarioEntity;
import br.com.onebyone.auto4doc.db.model.*;
import br.com.onebyone.auto4doc.db.repository.BoletoFilter;
import br.com.onebyone.auto4doc.model.*;
import br.com.onebyone.auto4doc.service.ExportProgressStore;
import br.com.onebyone.auto4doc.service.BoletoExportJobService;
import br.com.onebyone.auto4doc.service.BoletoService;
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
@Api(value = "Boleto")
@RestController
@CrossOrigin(origins = "*")
@RequestMapping(value = "/boletos")
public class BoletoController {
    private static final String RECORD_NOT_FOUND = "Nenhum registro encontrado.";
    private static final String UNEXPECTED_ERROR = "Erro não esperado.";
    private final BoletoService boletoService;
    private final ExportProgressStore exportProgressStore;
    private final BoletoExportJobService boletoExportJobService;

    BoletoController(BoletoService boletoService, ExportProgressStore exportProgressStore, BoletoExportJobService boletoExportJobService) {
        this.boletoService = boletoService;
        this.exportProgressStore = exportProgressStore;
        this.boletoExportJobService = boletoExportJobService;
    }

    @ApiOperation(value = "Retorna boletos")
    @GetMapping()
    public ResponseEntity<ResponseDTO> search(BoletoFilter boletoFilter, Pageable pageable) {
        Optional<Page<BoletoDTO>> boletoEntities = Optional.ofNullable(boletoService.search(boletoFilter, pageable));
        if(boletoEntities.isEmpty()) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message(RECORD_NOT_FOUND)
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.INFO)
                .content(boletoEntities.get())
                .build();
        return ResponseEntity.ok(response);
    }

    @ApiOperation(value = "Retorna uma nota fiscal de serviço pelo ID")
    @GetMapping("/{id}")
    public ResponseEntity<ResponseDTO> getBoletoById(@PathVariable Long id) {
        try {
            BoletoEntity boleto = boletoService.findById(id); // Busca a nota no banco
            if (boleto == null) {
                ResponseDTO response = ResponseDTO.builder()
                        .level(ResponseLevel.ERROR)
                        .message(RECORD_NOT_FOUND)
                        .build();
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }

            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .content(boleto) // retorna o objeto BoletoEntity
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


    @ApiOperation(value = "Retorna lista de notas de serviço para integração entre sistemas")
    @GetMapping("/integration/boletos")
    public ResponseEntity<String> integration(
            @RequestParam(name = "xmlformat", defaultValue = "false") boolean xmlFormat,
            BoletoFilter boletoFilter) {

        BoletoDTOList boletoDTOList = boletoService.integration(boletoFilter);

        if (boletoDTOList == null || boletoDTOList.getDtoList().isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("request has empty body");
        } else {
            return ResponseEntity.ok((xmlFormat) ? boletoDTOList.asXmlString() : boletoDTOList.asJsonString());
        }
    }

    @ApiOperation(value = "Retornar xml da nota")
    @GetMapping("/xml/{id}")
    public ResponseEntity<ByteArrayResource> viewXml(@PathVariable Long id) {
        BoletoDTO boletoDTO = boletoService.getBoletoDTO(id);
        if (boletoDTO != null) {
            String filemame = "boleto-" + boletoDTO.getBeneficiario().getCpf_cnpj() + "-" + boletoDTO.getNumeroDocumento() + ".xml";

            ByteArrayResource resource = new ByteArrayResource(boletoDTO.asXmlString().getBytes(StandardCharsets.UTF_8));

            HttpHeaders httpHeaders = new HttpHeaders();
            httpHeaders.add("Content-Type", "application/xml; charset=utf-8");
            httpHeaders.add(HttpHeaders.CONTENT_DISPOSITION, String.format("inline;filename=\"%s\"", filemame));
            httpHeaders.setCacheControl("must-revalidate, post-check=0, pre-check=0");

            return ResponseEntity.ok().headers(httpHeaders).body(resource);
        }
        return new ResponseEntity<>(null, new HttpHeaders(), HttpStatus.NOT_FOUND);
    }

    @ApiOperation(value = "Retornar arquivos pdfs da lista de notas")
    @GetMapping("/pdfs")
    public ResponseEntity<ByteArrayResource> downloads(BoletoFilter boletoFilter) {
        File file = boletoService.downloadBoleto(boletoFilter);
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

    @ApiOperation(value = "Retornar arquivos xmls da lista de notas")
    @GetMapping("/xmls")
    public ResponseEntity<ByteArrayResource> downloadXmls(BoletoFilter boletoFilter) {
        File file = boletoService.downloadBoletoXmls(boletoFilter);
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


    @ApiOperation(value = "Visualizar arquivo pdf da lista de notas")
    @GetMapping("/view/{id}")
    public ResponseEntity<Object> viewPdf(@PathVariable Long id) {
        File file = boletoService.getPdfFile(id);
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

    @ApiOperation(value = "Visualizar arquivo pdf do historico da nota")
    @GetMapping("/historico/view/{id}")
    public ResponseEntity<Object> viewHistoricoPdfFile(@PathVariable Long id) {
        File file = boletoService.getHistoricoPdfFile(id);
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

    @ApiOperation(value = "Inicia exportação Excel assíncrona e retorna jobId para acompanhamento via WebSocket")
    @PostMapping("/excel/export")
    public ResponseEntity<ExportJobResponseDTO> startExportExcel(@RequestBody BoletoFilter boletoFilter) {
        String jobId = UUID.randomUUID().toString();
        exportProgressStore.put(jobId, ExportJobState.running(0));
        boletoExportJobService.runExport(jobId, boletoFilter);
        return ResponseEntity.ok(ExportJobResponseDTO.builder().jobId(jobId).build());
    }

    @ApiOperation(value = "Faz download do arquivo Excel gerado pela exportação assíncrona")
    @GetMapping("/excel/download/{jobId}")
    public ResponseEntity<ByteArrayResource> downloadExportExcel(@PathVariable String jobId) {
        return exportProgressStore.get(jobId)
                .filter(state -> state.getStatus() == ExportJobStatus.COMPLETED)
                .filter(state -> state.getFilePath() != null && Files.exists(state.getFilePath()))
                .map(state -> {
                    try {
                        Path path = state.getFilePath();
                        byte[] bytes = Files.readAllBytes(path);
                        String filename = state.getFilename() != null ? state.getFilename() : "boleto_export.xlsx";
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

    @ApiOperation(value = "Retorna notas da lista em formato xls")
    @GetMapping("/excel")
    public ResponseEntity<ByteArrayResource> exportExcel(BoletoFilter boletoFilter) {
        try {
            File file = boletoService.exportExcel(boletoFilter);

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

    @ApiOperation(value = "Retorna notas da lista em formato xls")
    @GetMapping("/csv")
    public ResponseEntity<ByteArrayResource> exportCSV(BoletoFilter boletoFilter) {
        try {
            File file = boletoService.exportCSV(boletoFilter);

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

    @ApiOperation(value = "Retorna quantidade de notas recepcionadas por periodo/empresa/estabelecimento")
    @GetMapping("/sumario")
    public ResponseEntity<ResponseDTO> apuracao(
            EmpresaFilter empresaFilter,
            @PageableDefault(sort = {"status"}, direction = Sort.Direction.ASC) Pageable pageable) {
        Page<SumarioEntity> sumarioEntityPage = boletoService.apuracao(empresaFilter, pageable);

        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.INFO)
                .content(sumarioEntityPage)
                .build();
        return ResponseEntity.ok(response);
    }

    @ApiOperation(value = "Retorna quantidade de notas recepcionadas por periodo/empresa/estabelecimento")
    @GetMapping("/sumario/excel")
    public ResponseEntity<ByteArrayResource> exportApuracaoExcel(EmpresaFilter empresaFilter) {
        try {
            File file = boletoService.exportApuracaoExcel(empresaFilter);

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

    @ApiOperation(value = "Atualizar nota fiscal de serviço")
    @PutMapping("/update/{id}")
    public ResponseEntity<ResponseDTO> updateBoleto(@PathVariable Long id, @RequestBody UpdateBoletoDTO dto) {
        try {
            BoletoEntity boleto = this.boletoService.findById(id);
            this.boletoService.updateStatus(boleto, dto);
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .message("Registro atualizado com sucesso")
                    .content(boleto)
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

    @ApiOperation(value = "Atualizar notas por planilha")
    @PostMapping("/status")
    public ResponseEntity<ResponseDTO> upload(@RequestParam("file") MultipartFile fileToUpload, Authentication authentication) {
        String userEmail = authentication.getName();
        boolean result = boletoService.updateStatusByWorksheet(fileToUpload, userEmail);
        if(result) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .message("Alteração de status do boleto realizada com sucesso!")
                    .build();
            return ResponseEntity.ok(response);
        } else {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Erro na Alteração de status do boleto.")
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
    }

    @ApiOperation(value = "Retorna lista de notas baixadas para alterar o indicador ind_baixado")
    @PutMapping("/integration/boletos/confirmDownload")
    public ResponseEntity<ConfirmDataResponse> confirmDownload(@RequestBody ConfirmDataRequest confirmDataRequest) {
        ConfirmDataResponse confirmDataResponse = new ConfirmDataResponse();
        List<ConfirmDataContent> contentList = confirmDataRequest.getConfirmDataContent();

        if ((contentList == null) || contentList.isEmpty()) {
            confirmDataResponse.setSuccess(false);
            confirmDataResponse.setErrorMessage("request has empty body");
            return ResponseEntity.badRequest().body(confirmDataResponse);
        } else {
            for (ConfirmDataContent content : contentList) {
                boletoService.confirmDownload(content.getDownloadedInvoiceId());
            }
            confirmDataResponse.setSuccess(true);

            return ResponseEntity.ok(confirmDataResponse);
        }
    }

    @ApiOperation(value = "Retornar o historico da nota")
    @GetMapping("/historico/{id}")
    public ResponseEntity<ResponseDTO> getHistorico(@PathVariable Long id, Pageable pageable) {
        try {
            Page<BoletoHistoricoEntity> boletoHistoricoEntityPage = this.boletoService.getHistorico(id, pageable);
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .message("Pequisa realizada com sucesso")
                    .content(boletoHistoricoEntityPage)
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
