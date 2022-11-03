package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.SumarioEntity;
import br.com.onebyone.auto4doc.db.model.EmpresaFilter;
import br.com.onebyone.auto4doc.db.model.ResponseDTO;
import br.com.onebyone.auto4doc.db.model.ResponseLevel;
import br.com.onebyone.auto4doc.db.model.UpdateNFSeDTO;
import br.com.onebyone.auto4doc.db.repository.NFSeFilter;
import br.com.onebyone.auto4doc.service.NFSeService;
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
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Api(value = "NFSe")
@RestController
@CrossOrigin(origins = "*")
@RequestMapping(value = "/nfses")
public class NFSeController {
    private final NFSeService nfseService;

    NFSeController(NFSeService nfseService) {
        this.nfseService = nfseService;
    }

    @ApiOperation(value = "Retorna notas")
    @GetMapping()
    public ResponseEntity<ResponseDTO> search(NFSeFilter nfSeFilter, Pageable pageable) {
        Optional<Page<NFSeEntity>> nfSeEntities = Optional.ofNullable(nfseService.search(nfSeFilter, pageable));
        if(nfSeEntities.isEmpty()) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Nenhum registro encontrado")
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.INFO)
                .content(nfSeEntities.get())
                .build();
        return ResponseEntity.ok(response);
    }

    @ApiOperation(value = "Cadastrar nota")
    @PostMapping()
    public ResponseEntity<ResponseDTO> insert(@RequestBody NFSeEntity NFSeEntity) {
        NFSeEntity nfse = nfseService.saveNFSe(NFSeEntity);
        if (nfse != null) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .message("Registro atualizado com sucesso")
                    .content(nfse)
                    .build();
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        }
        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.ERROR)
                .message("Erro não esperado")
                .build();
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }

    @ApiOperation(value = "Retornar arquivos pdfs da lista de notas")
    @GetMapping("/pdfs")
    public ResponseEntity<?> downloads(NFSeFilter nfSeFilter) {
        File file = nfseService.downloadNFSe(nfSeFilter);
        ResponseEntity<?> httpHeaders = getByteArrayResponse(file);
        if (httpHeaders != null) return httpHeaders;
        log.error("Nenhum registro encontrado");
        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.ERROR)
                .message("Nenhum registro encontrado")
                .build();
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    private static ResponseEntity<?> getByteArrayResponse(File file) {
        if (file != null) {
            try {
                Path path = Paths.get(file.getAbsolutePath());
                ByteArrayResource resource = new ByteArrayResource(Files.readAllBytes(path));

                HttpHeaders httpHeaders = new HttpHeaders();
                httpHeaders.add(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS, "Content-Disposition");
                httpHeaders.add(HttpHeaders.CONTENT_DISPOSITION, String.format("attachment;filename=\"%s\"", file.getName()));
                return ResponseEntity.ok()
                        .contentType(MediaType.valueOf("application/zip"))
                        .headers(httpHeaders)
                        .body(resource);
            } catch (IOException | NullPointerException e) {
                ResponseDTO response = ResponseDTO.builder()
                        .level(ResponseLevel.ERROR)
                        .message("Nenhum registro encontrado")
                        .build();
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            } finally {
                file.delete();
            }
        }
        return null;
    }

    @ApiOperation(value = "Visualizar arquivo pdf da lista de notas")
    @GetMapping("/view/{id}")
    public ResponseEntity<Object> viewPdf(@PathVariable Long id) {
        NFSeFilter filter = new NFSeFilter();
        filter.setId(id);
        File file = nfseService.downloadNFSe(filter);
        if (file != null) {
            try {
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
                log.error(e.getMessage());
                ResponseDTO response = ResponseDTO.builder()
                        .level(ResponseLevel.ERROR)
                        .message("Erro não esperado")
                        .build();
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
            } finally {
                file.delete();
            }
        }
        log.error("Nenhum registro encontrado");
        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.ERROR)
                .message("Nenhum registro encontrado")
                .build();
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ApiOperation(value = "Retorna notas da lista em formato xls")
    @GetMapping("/excel")
    public ResponseEntity<?> exportExcel(NFSeFilter nfSeFilter) {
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

                file.delete();

                return responseEntity;
            }
            log.error("Nenhum registro encontrado");
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Nenhum registro encontrado")
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        } catch (Exception e) {
            log.error(e.getMessage());
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Erro não esperado")
                    .build();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @ApiOperation(value = "Retorna notas da lista em formato xls")
    @GetMapping("/csv")
    public ResponseEntity<?> exportCSV(NFSeFilter nfSeFilter) {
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

                file.delete();

                return responseEntity;
            }
            log.error("Nenhum registro encontrado");
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Nenhum registro encontrado")
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        } catch (Exception e) {
            log.error(e.getMessage());
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Erro não esperado")
                    .build();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @ApiOperation(value = "Retorna quantidade de notas recepcionadas por periodo/empresa/estabelecimento")
    @GetMapping("/sumario")
    public ResponseEntity<ResponseDTO> apuracao(EmpresaFilter empresaFilter, Pageable pageable) {
        Page<SumarioEntity> sumarioEntityPage = nfseService.apuracao(empresaFilter, pageable);

        // Check if list contains only nulls
        boolean nullsOnly = sumarioEntityPage.getContent().stream().allMatch(Objects::isNull);

        ResponseDTO response;
        if (nullsOnly) {
            response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Nenhum registro encontrado")
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
        response = ResponseDTO.builder()
                .level(ResponseLevel.INFO)
                .content(sumarioEntityPage)
                .build();
        return ResponseEntity.ok(response);
    }

    @ApiOperation(value = "Retorna quantidade de notas recepcionadas por periodo/empresa/estabelecimento")
    @GetMapping("/sumario/excel")
    public ResponseEntity<?> exportApuracaoExcel(EmpresaFilter empresaFilter, Pageable pageable) {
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

                file.delete();

                return responseEntity;
            }
            log.info("Nenhum registro encontrado");
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Nenhum registro encontrado")
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        } catch (Exception e) {
            log.error(e.getMessage());
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Erro não esperado")
                    .build();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @ApiOperation(value = "Atualizar nota fiscal de serviço")
    @PutMapping("/{id}")
    public ResponseEntity<ResponseDTO> updateNFSe(@PathVariable Long id, @RequestBody UpdateNFSeDTO dto) {
        try {
            NFSeEntity nfse = this.nfseService.findById(id);
            this.nfseService.updateNFSe(nfse, dto);
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .message("Registro atualizado com sucesso")
                    .content(nfse)
                    .build();
            return ResponseEntity.ok(response);
        } catch(IllegalArgumentException e) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Nenhum registro encontrado")
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
    }

    @ApiOperation(value = "Enviar notas para arquivo S3")
    @PostMapping("/status")
    public ResponseEntity<ResponseDTO> upload(@RequestParam("file") MultipartFile fileToUpload) {
        boolean result = nfseService.updateStatusNFSe(fileToUpload);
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


}
