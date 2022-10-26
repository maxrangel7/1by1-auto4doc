package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.SumarioEntity;
import br.com.onebyone.auto4doc.db.entity.UsuarioEntity;
import br.com.onebyone.auto4doc.db.model.ResponseDTO;
import br.com.onebyone.auto4doc.db.model.ResponseLevel;
import br.com.onebyone.auto4doc.db.model.UpdateNFSeDTO;
import br.com.onebyone.auto4doc.db.repository.NFSeFilter;
import br.com.onebyone.auto4doc.service.NFSeService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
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

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;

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
    public ResponseEntity<Page<NFSeEntity>> search(NFSeFilter nfSeFilter, Pageable pageable) {
        Optional<Page<NFSeEntity>> nfSeEntities = Optional.ofNullable(nfseService.search(nfSeFilter, pageable));
        return nfSeEntities.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @ApiOperation(value = "Cadastrar nota")
    @PostMapping()
    public ResponseEntity<NFSeEntity> insert(@RequestBody NFSeEntity NFSeEntity) {
        NFSeEntity nfse = nfseService.saveNFSe(NFSeEntity);
        if (nfse != null) {
            return ResponseEntity.status(HttpStatus.CREATED).body(nfse);
        }
        return ResponseEntity.internalServerError().build();
    }

    @ApiOperation(value = "Retornar arquivos pdfs da lista de notas")
    @GetMapping("/pdfs")
    public ResponseEntity<ByteArrayResource> downloads(NFSeFilter nfSeFilter) {
        File file = nfseService.downloadNFSe(nfSeFilter);
        ResponseEntity<ByteArrayResource> httpHeaders = getByteArrayResponse(file);
        if (httpHeaders != null) return httpHeaders;
        return ResponseEntity.badRequest().build();
    }

    private static ResponseEntity<ByteArrayResource> getByteArrayResponse(File file) {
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
                return ResponseEntity.notFound().build();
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
                return new ResponseEntity<>(e.toString(), HttpStatus.INTERNAL_SERVER_ERROR);
            } finally {
                file.delete();
            }
        }
        return new ResponseEntity<>("File not found.", HttpStatus.BAD_REQUEST);
    }

    @ApiOperation(value = "Retorna notas da lista em formato xls")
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

                file.delete();

                return responseEntity;
            }
            // No data
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @ApiOperation(value = "Retorna notas da lista em formato xls")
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

                file.delete();

                return responseEntity;
            }
            // No data
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @ApiOperation(value = "Retornar sumario de notas por estabelecimento")
    @GetMapping("/sumario/estabelecimentos/{codigo}")
    public ResponseEntity<SumarioEntity> porEstabelecimento(@PathVariable String codigo, @RequestParam String periodoDe, @RequestParam String periodoAte) {
        return new ResponseEntity<>(nfseService.porEstabelecimento(codigo, periodoDe, periodoAte), HttpStatus.OK);
    }

    @ApiOperation(value = "Atualizar nota fiscal de serviço")
    @PutMapping("/{id}")
    public ResponseEntity<NFSeEntity> updateNFSe(@PathVariable Long id, @RequestBody UpdateNFSeDTO dto) {
        try {
            NFSeEntity nfse = this.nfseService.findById(id);
            this.nfseService.updateNFSe(nfse, dto);
            return ResponseEntity.ok(nfse);
        } catch(IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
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
