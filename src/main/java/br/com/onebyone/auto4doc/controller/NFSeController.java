    package br.com.onebyone.auto4doc.controller;
    
    import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
    import br.com.onebyone.auto4doc.db.entity.NFSeHistoricoEntity;
    import br.com.onebyone.auto4doc.db.entity.SumarioEntity;
    import br.com.onebyone.auto4doc.db.model.*;
    import br.com.onebyone.auto4doc.db.repository.NFSeFilter;
    import br.com.onebyone.auto4doc.model.*;
    import br.com.onebyone.auto4doc.service.ExportProgressStore;
    import br.com.onebyone.auto4doc.service.NFSeExportJobService;
    import br.com.onebyone.auto4doc.service.NFSeService;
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
    @Api(value = "NFSe")
    @RestController
    @CrossOrigin(origins = "*")
    @RequestMapping(value = "/nfses")
    public class NFSeController {
        private static final String RECORD_NOT_FOUND = "Nenhum registro encontrado.";
        private static final String UNEXPECTED_ERROR = "Erro não esperado.";
        private final NFSeService nfseService;
        private final ExportProgressStore exportProgressStore;
        private final NFSeExportJobService nfSeExportJobService;
    
        NFSeController(NFSeService nfseService, ExportProgressStore exportProgressStore, NFSeExportJobService nfSeExportJobService) {
            this.nfseService = nfseService;
            this.exportProgressStore = exportProgressStore;
            this.nfSeExportJobService = nfSeExportJobService;
        }

        @ApiOperation(
                value = "Consulta notas fiscais de serviço",
                notes = "Realiza uma pesquisa paginada de notas fiscais de serviço eletrônicas utilizando os filtros informados."
        )
        @GetMapping()
        public ResponseEntity<ResponseDTO> search(NFSeFilter nfseFilter, Pageable pageable) {
            Optional<Page<NFSeDTO>> nfSeEntities = Optional.ofNullable(nfseService.search(nfseFilter, pageable));
            if(nfSeEntities.isEmpty()) {
                ResponseDTO response = ResponseDTO.builder()
                        .level(ResponseLevel.ERROR)
                        .message(RECORD_NOT_FOUND)
                        .build();
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .content(nfSeEntities.get())
                    .build();
            return ResponseEntity.ok(response);
        }

        @ApiOperation(
                value = "Consulta NFS-e por ID",
                notes = "Retorna os dados de uma nota fiscal de serviço eletrônica a partir do identificador informado."
        )
        @GetMapping("/{id}")
        public ResponseEntity<ResponseDTO> getNFSeById(@PathVariable Long id) {
            try {
                NFSeEntity nfse = nfseService.findById(id); // Busca a nota no banco
                if (nfse == null) {
                    ResponseDTO response = ResponseDTO.builder()
                            .level(ResponseLevel.ERROR)
                            .message(RECORD_NOT_FOUND)
                            .build();
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
                }
    
                ResponseDTO response = ResponseDTO.builder()
                        .level(ResponseLevel.INFO)
                        .content(nfse) // retorna o objeto NFSeEntity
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
                value = "Consulta NFS-e para integração",
                notes = "Retorna uma lista de NFS-e para integração entre sistemas nos formatos JSON ou XML."
        )
        @GetMapping("/integration/nfses")
        public ResponseEntity<String> integration(
                @RequestParam(name = "xmlformat", defaultValue = "false") boolean xmlFormat,
                NFSeFilter nfseFilter) {
    
            NFSeDTOList nfseDTOList = nfseService.integration(nfseFilter);
    
            if (nfseDTOList == null || nfseDTOList.getDtoList().isEmpty()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("request has empty body");
            } else {
                return ResponseEntity.ok((xmlFormat) ? nfseDTOList.asXmlString() : nfseDTOList.asJsonString());
            }
        }

        @ApiOperation(
                value = "Visualiza XML da NFS-e",
                notes = "Retorna o conteúdo XML de uma nota fiscal de serviço eletrônica."
        )
        @GetMapping("/xml/{id}")
        public ResponseEntity<ByteArrayResource> viewXml(@PathVariable Long id) {
            NFSeDTO nfSeDTO = nfseService.getNFSeDTO(id);
            if (nfSeDTO != null) {
                String filemame = "nfse-" + nfSeDTO.getPrestador().getCpf_cnpj() + "-" + nfSeDTO.getNumeroNota() + ".xml";
    
                ByteArrayResource resource = new ByteArrayResource(nfSeDTO.asXmlString().getBytes(StandardCharsets.UTF_8));
    
                HttpHeaders httpHeaders = new HttpHeaders();
                httpHeaders.add("Content-Type", "application/xml; charset=utf-8");
                httpHeaders.add(HttpHeaders.CONTENT_DISPOSITION, String.format("inline;filename=\"%s\"", filemame));
                httpHeaders.setCacheControl("must-revalidate, post-check=0, pre-check=0");
    
                return ResponseEntity.ok().headers(httpHeaders).body(resource);
            }
            return new ResponseEntity<>(null, new HttpHeaders(), HttpStatus.NOT_FOUND);
        }

        @ApiOperation(
                value = "Baixa PDFs das NFS-e",
                notes = "Gera um arquivo compactado contendo os PDFs das NFS-e encontradas pelos filtros informados."
        )
        @GetMapping("/pdfs")
        public ResponseEntity<ByteArrayResource> downloads(NFSeFilter nfSeFilter) {
            File file = nfseService.downloadNFSe(nfSeFilter);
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
                value = "Baixa XMLs das NFS-e",
                notes = "Gera um arquivo compactado contendo os XMLs das NFS-e encontradas pelos filtros informados."
        )
        @GetMapping("/xmls")
        public ResponseEntity<ByteArrayResource> downloadXmls(NFSeFilter nfSeFilter) {
            File file = nfseService.downloadNFSeXmls(nfSeFilter);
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
                value = "Visualiza PDF da NFS-e",
                notes = "Exibe o arquivo PDF associado à NFS-e informada."
        )
        @GetMapping("/view/{id}")
        public ResponseEntity<Object> viewPdf(@PathVariable Long id) {
            File file = nfseService.getPdfFile(id);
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
                value = "Visualiza PDF do histórico da NFS-e",
                notes = "Exibe o arquivo PDF associado ao histórico da NFS-e informada."
        )
        @GetMapping("/historico/view/{id}")
        public ResponseEntity<Object> viewHistoricoPdfFile(@PathVariable Long id) {
            File file = nfseService.getHistoricoPdfFile(id);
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
                value = "Inicia exportação assíncrona de NFS-e para Excel",
                notes = "Inicia uma exportação em segundo plano e retorna o identificador do processamento para acompanhamento."
        )
        @PostMapping("/excel/export")
        public ResponseEntity<ExportJobResponseDTO> startExportExcel(@RequestBody NFSeFilter nfSeFilter) {
            String jobId = UUID.randomUUID().toString();
            exportProgressStore.put(jobId, ExportJobState.running(0));
            nfSeExportJobService.runExport(jobId, nfSeFilter);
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
                            String filename = state.getFilename() != null ? state.getFilename() : "nfse_export.xlsx";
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
                value = "Exporta NFS-e para Excel",
                notes = "Gera e realiza o download de um arquivo Excel contendo as NFS-e encontradas pelos filtros informados."
        )
        @GetMapping("/excel")
        public ResponseEntity<ByteArrayResource> exportExcel(NFSeFilter nfSeFilter) {
            try {
                File file = nfseService.exportExcel(nfSeFilter);
    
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
                value = "Exporta NFS-e para CSV",
                notes = "Gera e realiza o download de um arquivo CSV contendo as NFS-e encontradas pelos filtros informados."
        )
        @GetMapping("/csv")
        public ResponseEntity<ByteArrayResource> exportCSV(NFSeFilter nfSeFilter) {
            try {
                File file = nfseService.exportCSV(nfSeFilter);
    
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
                value = "Consulta resumo de NFS-e",
                notes = "Retorna um resumo consolidado da quantidade de NFS-e por período, empresa e estabelecimento."
        )
        @GetMapping("/sumario")
        public ResponseEntity<ResponseDTO> apuracao(
                EmpresaFilter empresaFilter,
                @PageableDefault(sort = {"status"}, direction = Sort.Direction.ASC) Pageable pageable) {
            Page<SumarioEntity> sumarioEntityPage = nfseService.apuracao(empresaFilter, pageable);
    
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .content(sumarioEntityPage)
                    .build();
            return ResponseEntity.ok(response);
        }

        @ApiOperation(
                value = "Exporta resumo de NFS-e para Excel",
                notes = "Gera um arquivo Excel contendo o resumo consolidado das NFS-e."
        )
        @GetMapping("/sumario/excel")
        public ResponseEntity<ByteArrayResource> exportApuracaoExcel(EmpresaFilter empresaFilter) {
            try {
                File file = nfseService.exportApuracaoExcel(empresaFilter);
    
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
                value = "Atualiza NFS-e",
                notes = "Atualiza as informações e o status da NFS-e informada."
        )
        @PutMapping("/update/{id}")
        public ResponseEntity<ResponseDTO> updateNFSe(@PathVariable Long id, @RequestBody UpdateNFSeDTO dto) {
            try {
                NFSeEntity nfse = this.nfseService.findById(id);
                this.nfseService.updateStatus(nfse, dto);
                ResponseDTO response = ResponseDTO.builder()
                        .level(ResponseLevel.INFO)
                        .message("Registro atualizado com sucesso")
                        .content(nfse)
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
                value = "Atualiza status de NFS-e por planilha",
                notes = "Processa uma planilha e realiza a atualização em lote dos status das NFS-e."
        )
        @PostMapping("/status")
        public ResponseEntity<ResponseDTO> upload(@RequestParam("file") MultipartFile fileToUpload, Authentication authentication) {
            String userEmail = authentication.getName();
            boolean result = nfseService.updateStatusByWorksheet(fileToUpload, userEmail);
            if(result) {
                ResponseDTO response = ResponseDTO.builder()
                        .level(ResponseLevel.INFO)
                        .message("Alteração de status da NFS-e realizada com sucesso!")
                        .build();
                return ResponseEntity.ok(response);
            } else {
                ResponseDTO response = ResponseDTO.builder()
                        .level(ResponseLevel.ERROR)
                        .message("Erro na Alteração de status da NFS-e.")
                        .build();
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }
        }

        @ApiOperation(
                value = "Confirma download de NFS-e integradas",
                notes = "Confirma o download das NFS-e retornadas pela integração e atualiza o indicador de processamento."
        )
        @PutMapping("/integration/nfses/confirmDownload")
        public ResponseEntity<ConfirmDataResponse> confirmDownload(@RequestBody ConfirmDataRequest confirmDataRequest) {
            ConfirmDataResponse confirmDataResponse = new ConfirmDataResponse();
            List<ConfirmDataContent> contentList = confirmDataRequest.getConfirmDataContent();
    
            if ((contentList == null) || contentList.isEmpty()) {
                confirmDataResponse.setSuccess(false);
                confirmDataResponse.setErrorMessage("request has empty body");
                return ResponseEntity.badRequest().body(confirmDataResponse);
            } else {
                for (ConfirmDataContent content : contentList) {
                    nfseService.confirmDownload(content.getDownloadedInvoiceId());
                }
                confirmDataResponse.setSuccess(true);
    
                return ResponseEntity.ok(confirmDataResponse);
            }
        }

        @ApiOperation(
                value = "Consulta histórico da NFS-e",
                notes = "Retorna o histórico de alterações e eventos registrados para a NFS-e informada."
        )
        @GetMapping("/historico/{id}")
        public ResponseEntity<ResponseDTO> getHistorico(@PathVariable Long id, Pageable pageable) {
            try {
                Page<NFSeHistoricoEntity> nfSeHistoricoEntityPage = this.nfseService.getHistorico(id, pageable);
                ResponseDTO response = ResponseDTO.builder()
                        .level(ResponseLevel.INFO)
                        .message("Pequisa realizada com sucesso")
                        .content(nfSeHistoricoEntityPage)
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
