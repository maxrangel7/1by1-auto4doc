package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.config.AwsS3Config;
import br.com.onebyone.auto4doc.db.model.ResponseDTO;
import br.com.onebyone.auto4doc.db.model.ResponseLevel;
import br.com.onebyone.auto4doc.service.DocumentService;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Slf4j
@RestController
@CrossOrigin(origins = "*")
@RequestMapping(value = "/manuais")
public class DocumentationController {
    private static final String FILE_NOT_FOUND = "Arquivo não encontrado.";
    private static final String UNEXPECTED_ERROR = "Erro não esperado.";
    private final DocumentService documentService;
    private final AwsS3Config awsS3Config;

    public DocumentationController(DocumentService documentService, AwsS3Config awsS3Config) {
        this.documentService = documentService;
        this.awsS3Config = awsS3Config;
    }

    @ApiOperation(
            value = "Visualiza manual em PDF",
            notes = "Retorna um arquivo PDF de manual armazenado no repositório de documentos da aplicação."
    )
    @GetMapping("/{filename}")
    public ResponseEntity<Object> returnManual(@PathVariable String filename) {
        File file = documentService.downloadPdfFile(awsS3Config.getBaseBucketName() + "/manuais", filename);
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
        log.error(FILE_NOT_FOUND);
        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.ERROR)
                .message(FILE_NOT_FOUND)
                .build();
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }
}
