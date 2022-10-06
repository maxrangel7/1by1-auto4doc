package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.UploadEntity;
import br.com.onebyone.auto4doc.service.UploadService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@Api(value = "Upload")
@RestController
@CrossOrigin(origins = "*")
@RequestMapping(value = "/upload")
public class UploadController {

    private final UploadService uploadService;

    public UploadController(UploadService uploadService) {
        this.uploadService = uploadService;
    }

    @ApiOperation(value = "Enviar notas para arquivo S3")
    @PostMapping("/pdfs")
    public ResponseEntity<String> upload(Authentication authentication, @RequestParam("files") MultipartFile[] fileToUpload) {
        if(authentication == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        boolean b = uploadService.sendNFSeToS3(authentication.getName(), fileToUpload);
        return b ? ResponseEntity.ok("PDF(s) Gravado(s) com sucesso!") : ResponseEntity.notFound().build();
    }

    @ApiOperation(value = "Retorna situação das notas enviadas pelo operador")
    @GetMapping("/status")
    public ResponseEntity<Page<UploadEntity>> listUploadStatus(Authentication authentication, Pageable pageable) {
        Page<UploadEntity> result = uploadService.findByUsuario(authentication.getName(), pageable);
        return ResponseEntity.ok(result);
    }
}
