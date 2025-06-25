package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.UploadEntity;
import br.com.onebyone.auto4doc.db.entity.UsuarioEntity;
import br.com.onebyone.auto4doc.db.model.ResponseDTO;
import br.com.onebyone.auto4doc.db.model.ResponseLevel;
import br.com.onebyone.auto4doc.db.model.UpdateOrdemNumberDTO;
import br.com.onebyone.auto4doc.db.model.UploadStatus;
import br.com.onebyone.auto4doc.db.repository.UploadFilter;
import br.com.onebyone.auto4doc.model.UploadDTO;
import br.com.onebyone.auto4doc.model.transformation.UploadEntityToUploadDTO;
import br.com.onebyone.auto4doc.service.NFSeService;
import br.com.onebyone.auto4doc.service.UploadService;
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
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Api(value = "Upload")
@RestController
@CrossOrigin(origins = "*")
@RequestMapping(value = "/uploads")
@Slf4j
public class UploadController {
    private static final String RECORD_NOT_FOUND = "Nenhum registro encontrado.";
    private final NFSeService nfseService;
    private final UploadService uploadService;
    private final UsuarioService usuarioService;

    public UploadController(NFSeService nfseService, UploadService uploadService,
                            UsuarioService usuarioService) {
        this.nfseService = nfseService;
        this.uploadService = uploadService;
        this.usuarioService = usuarioService;
    }

    @ApiOperation(value = "Retorna notas conforme filtro")
    @GetMapping("/view/search")
    public ResponseEntity<ResponseDTO> search(Authentication authentication, UploadFilter uploadFilter, Pageable pageable) {
        UsuarioEntity usuario = usuarioService.findByEmail(authentication.getName());
        uploadFilter.setUsuario(usuario.getId());

        Optional<Page<UploadEntity>> nfSeEntities = Optional.ofNullable(uploadService.search(uploadFilter, pageable));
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

    @ApiOperation(value = "Enviar notas para arquivo S3")
    @PostMapping("/pdfs")
    public ResponseEntity<ResponseDTO> upload(Authentication authentication, @RequestParam("files") MultipartFile[] fileToUpload) {
        if (authentication == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        UsuarioEntity usuario = usuarioService.findByEmail(authentication.getName());
        boolean result = uploadService.sendNFSeToS3(usuario, fileToUpload);
        if(result) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .message("PDF(s) Gravado(s) com sucesso!")
                    .build();
            return ResponseEntity.ok(response);
        } else {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Erro ao gravar o(s) PDF(s)")
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
    }

    @ApiOperation(value = "Retorna situação das notas enviadas pelo operador")
    @GetMapping("/status")
    public ResponseEntity<ResponseDTO> listUploadStatus(Authentication authentication, Pageable pageable) {
        Page<UploadEntity> result = uploadService.findByUsuario(authentication.getName(), pageable);
        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.INFO)
                .content(result)
                .build();
        return ResponseEntity.ok(response);
    }

    @ApiOperation(value = "Visualizar o protocolo do arquivo recebido")
    @GetMapping("/protocolo/{id}")
    public ResponseEntity<Object> protocolo(@PathVariable String id) {
        ByteArrayOutputStream baos;
        try {
            baos = uploadService.getProtocolPdf(id);
            ByteArrayResource resource = new ByteArrayResource(baos.toByteArray());

            HttpHeaders httpHeaders = new HttpHeaders();
            httpHeaders.setContentType(MediaType.parseMediaType("application/pdf"));
            httpHeaders.add(HttpHeaders.CONTENT_DISPOSITION, String.format("inline;filename=prot_%s.pdf", id));
            httpHeaders.setCacheControl("must-revalidate, post-check=0, pre-check=0");

            return ResponseEntity.ok()
                    .headers(httpHeaders)
                    .body(resource);

        } catch (Exception e) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Protocolo não encontrado")
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
    }

    @ApiOperation(value = "Visualizar arquivo pdf da lista de upload de notas")
    @GetMapping("/view/{id}")
    public ResponseEntity<Object> viewPdf(@PathVariable String id) {
        File file = null;
        try {
            file = uploadService.getNFSeFile(id);
            Path path = Paths.get(file.getAbsolutePath());
            ByteArrayResource resource = new ByteArrayResource(Files.readAllBytes(path));

            HttpHeaders httpHeaders = new HttpHeaders();
            httpHeaders.setContentType(MediaType.parseMediaType("application/pdf"));
            httpHeaders.add(HttpHeaders.CONTENT_DISPOSITION, String.format("inline;filename=\"%s\"", file.getName()));
            httpHeaders.setCacheControl("must-revalidate, post-check=0, pre-check=0");

            return ResponseEntity.ok()
                    .headers(httpHeaders)
                    .body(resource);
        } catch (IOException | NullPointerException e) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Erro ao obter registro")
                    .build();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        } catch (Exception e) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Arquivo não encontrado")
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        } finally {
            if (file != null) {
                try {
                    Files.delete(file.toPath());
                } catch (IOException e) {
                    log.error(e.toString());
                }
            }
        }
    }

    @ApiOperation(value = "Deletar registro da lista de upload de notas")
    @DeleteMapping("/{id}")
    public ResponseEntity<Object> deleteUpload(@PathVariable String id) {
        try {
            uploadService.deleteUploadData(id);
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .message("Registro removido com sucesso")
                    .build();
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Arquivo não encontrado")
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
    }

    @ApiOperation(value = "Atualizar numero do pedido da Nota Fiscal")
    @PutMapping("/{id}/alterapedido")
    public ResponseEntity<ResponseDTO> updateOrderNumberByUploadId(@PathVariable UUID id, @RequestBody UpdateOrdemNumberDTO dto) {
        try {
            Optional<UploadEntity> uploadEntityOptional = uploadService.findById(id);
            if (uploadEntityOptional.isPresent()) {
                UploadEntity uploadEntity = uploadEntityOptional.get();
                uploadEntity.setOrdemServico(dto.getOrdemServico());
                uploadEntity.setOrdemServicoLinha(dto.getOrdemServicoLinha());

                uploadService.saveUploadData(uploadEntity);

                NFSeEntity nfse = nfseService.updateOrderNumber(id, dto);
                ResponseDTO response = ResponseDTO.builder()
                        .level(ResponseLevel.INFO)
                        .message("Registro atualizado com sucesso")
                        .content(nfse)
                        .build();
                return ResponseEntity.ok(response);
            } else {
                ResponseDTO response = ResponseDTO.builder()
                        .level(ResponseLevel.ERROR)
                        .message(RECORD_NOT_FOUND)
                        .build();
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }
        } catch(IllegalArgumentException e) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message(RECORD_NOT_FOUND)
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
    }

    @ApiOperation(value = "Retorna notas da lista em formato xls")
    @GetMapping("/view/excel")
    public ResponseEntity<ByteArrayResource> exportExcel(Authentication authentication, UploadFilter uploadFilter) {
        UsuarioEntity usuario = usuarioService.findByEmail(authentication.getName());
        uploadFilter.setUsuario(usuario.getId());

        try {
            File file = uploadService.exportExcel(uploadFilter);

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

    @ApiOperation(value = "Retornar os arquivos pdfs da lista de notas")
    @GetMapping("view/pdfs")
    public ResponseEntity<ByteArrayResource> downloads(Authentication authentication, UploadFilter uploadFilter) {
        UsuarioEntity usuario = usuarioService.findByEmail(authentication.getName());
        uploadFilter.setUsuario(usuario.getId());

        File file = uploadService.downloadNFSe(uploadFilter);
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

    @ApiOperation(value = "Suporte - Retorna lista de arquivos carregados pelo fornecedor")
    @GetMapping("/support/search")
    public ResponseEntity<ResponseDTO> search(UploadFilter uploadFilter) {
        Optional<List<UploadEntity>> uploadEntities = Optional.ofNullable(uploadService.search(uploadFilter));
        if(uploadEntities.isEmpty()) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message(RECORD_NOT_FOUND)
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.INFO)
                .content(uploadEntities.get())
                .build();
        return ResponseEntity.ok(response);
    }

    @ApiOperation(value = "Suporte - Retorna lista de arquivos carregados pelo fornecedor em formato xls")
    @GetMapping("/support/excel")
    public ResponseEntity<ByteArrayResource> exportExcel(UploadFilter uploadFilter) {
        try {
            File file = uploadService.exportExcel(uploadFilter);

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

    @ApiOperation(value = "Enviar notas para arquivo S3 para reprocessamento")
    @PostMapping("/support/reprocess")
    public ResponseEntity<ResponseDTO> reprocessUploadedFile(Authentication authentication, @RequestParam("uploadId") String uploadId, @RequestParam("file") MultipartFile fileToUpload) {
        if (authentication == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        boolean result = uploadService.reprocessUploadedFile(uploadId, fileToUpload);
        if(result) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .message("PDF carregado com sucesso para reprocessamento.")
                    .build();
            return ResponseEntity.ok(response);
        } else {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Erro ao carregar o PDF para reprocessamento.")
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
    }

    @ApiOperation(value = "Atualizar status do upload")
    @PutMapping("/support/update-status/{uploadId}")
    public ResponseEntity<ResponseDTO> updateUpload(Authentication authentication, @PathVariable("uploadId") String uploadId, @RequestBody UploadDTO uploadDTO) {
        if (authentication == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        UploadEntity uploadEntity = uploadService.updateStatus(UUID.fromString(uploadId), uploadDTO);
        if(uploadEntity != null) {
            UploadEntityToUploadDTO uploadEntityToUploadDTO = new UploadEntityToUploadDTO();

            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .content(new UploadEntityToUploadDTO().transform(uploadEntity))
                    .message("Registro alterado.")
                    .build();
            return ResponseEntity.ok(response);
        } else {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Registro inexistente.")
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
    }

    @ApiOperation(value = "Retorna notas para análise")
    @GetMapping("/analise")
    public ResponseEntity<ResponseDTO> listarNotasParaAnalise(UploadFilter filter, Pageable pageable) {
        Optional<Page<UploadEntity>> uploadEntities = Optional.ofNullable(uploadService.search(filter, pageable));
        if(uploadEntities.isEmpty()) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message(RECORD_NOT_FOUND)
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
        List<UploadEntity> filtered = uploadEntities.get().stream()
                .filter(e -> e.getSituacao() != UploadStatus.RECEIVED)
                .filter(e -> {
                    if (e.getSituacao() == UploadStatus.REJECTED) {
                        return List.of("001", "002", "003", "004", "005").contains(e.getMensagem().getCodigo());
                    }
                    return true; // mantém PROCESSING, WAITING, etc.
                })
                .collect(Collectors.toList());


        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.INFO)
                .content(filtered)
                .build();
        return ResponseEntity.ok(response);
    }

    @ApiOperation(value = "Visualizar arquivo pdf da lista de upload de notas")
    @GetMapping("/analise/view/{id}")
    public ResponseEntity<Object> viewPdfAnalise(@PathVariable String id) {
        File file = null;
        try {
            file = uploadService.getNFSeFile(id);
            Path path = Paths.get(file.getAbsolutePath());
            ByteArrayResource resource = new ByteArrayResource(Files.readAllBytes(path));

            HttpHeaders httpHeaders = new HttpHeaders();
            httpHeaders.setContentType(MediaType.parseMediaType("application/pdf"));
            httpHeaders.add(HttpHeaders.CONTENT_DISPOSITION, String.format("inline;filename=\"%s\"", file.getName()));
            httpHeaders.setCacheControl("must-revalidate, post-check=0, pre-check=0");

            return ResponseEntity.ok()
                    .headers(httpHeaders)
                    .body(resource);
        } catch (IOException | NullPointerException e) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Erro ao obter registro")
                    .build();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        } catch (Exception e) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Arquivo não encontrado")
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        } finally {
            if (file != null) {
                try {
                    Files.delete(file.toPath());
                } catch (IOException e) {
                    log.error(e.toString());
                }
            }
        }
    }
}
