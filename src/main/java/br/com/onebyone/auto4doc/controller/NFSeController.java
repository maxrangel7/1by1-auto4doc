package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.SumarioEntity;
import br.com.onebyone.auto4doc.db.entity.UploadEntity;
import br.com.onebyone.auto4doc.db.repository.NFSeFilter;
import br.com.onebyone.auto4doc.service.NFSeService;
import br.com.onebyone.auto4doc.service.UploadService;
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
    private final UploadService uploadService;

    NFSeController(NFSeService nfseService, UploadService uploadService) {
        this.nfseService = nfseService;
        this.uploadService = uploadService;
    }

    @ApiOperation(value = "Retorna notas")
    @GetMapping()
    public ResponseEntity<Page<NFSeEntity>> search(NFSeFilter nfSeFilter, Pageable pageable) {
        Optional<Page<NFSeEntity>> nfSeEntities = Optional.ofNullable(nfseService.search(nfSeFilter, pageable));
        return nfSeEntities.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @ApiOperation(value = "Enviar notas para arquivo S3")
    @PostMapping("/pdfs")
    public ResponseEntity<String> upload(Authentication authentication, @RequestParam("files") MultipartFile[] fileToUpload) {
        boolean b = nfseService.sendNFSeToS3(authentication.getName(), fileToUpload);
        return b ? ResponseEntity.ok("PDF(s) Gravado(s) com sucesso!") : ResponseEntity.notFound().build();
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

    @ApiOperation(value = "Visualizar arquivo pdf da lista de notas")
    @GetMapping("/view")
    public ResponseEntity<ByteArrayResource> visualisarPdf(NFSeFilter nfSeFilter) {
        File file = nfseService.downloadNFSe(nfSeFilter);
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
            return ResponseEntity.notFound().build();
        } finally {
            file.delete();
        }
    }

    @ApiOperation(value = "Retorna notas da lista em formato xls")
    @GetMapping("/excel")
    public ResponseEntity<ByteArrayResource> exportExcel(NFSeFilter nfSeFilter) {
        try {
            File file = nfseService.exportExcel(nfSeFilter);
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
        } catch (IOException e) {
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
        } catch (IOException e) {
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

    @ApiOperation(value = "Retorna situacao das notas enviadas pelo operador")
    @GetMapping("/status")
    public ResponseEntity<Page<UploadEntity>> listUploadStatus(Authentication authentication, Pageable pageable) {
        Page<UploadEntity> result = uploadService.findByUsuario(authentication.getName(), pageable);
        return ResponseEntity.ok(result);
    }
}
