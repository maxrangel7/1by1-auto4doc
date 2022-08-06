package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.NotaFiscalEntity;
import br.com.onebyone.auto4doc.db.repository.NotaFiscalFilter;
import br.com.onebyone.auto4doc.service.NotaService;

import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;

import org.springframework.beans.factory.annotation.Autowired;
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
import java.util.Optional;

@Api(value = "API REST Auto4Doc")
@CrossOrigin(origins = "*")
@RestController
@RequestMapping(value = "/notas")
public class NotasController {
    private final NotaService notaService;

    NotasController(NotaService notaService){
        this.notaService = notaService;
    }

    @ApiOperation(value = "Consultar notas")
    @GetMapping()
    public ResponseEntity<Page<NotaFiscalEntity>> search(NotaFiscalFilter notaFiscalFilter, Pageable page){
        Optional<Page<NotaFiscalEntity>> lancamento = Optional.ofNullable(notaService.findAll(notaFiscalFilter, page));
        return lancamento.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @ApiOperation(value = "Enviar notas para arquivo S3")
    @PostMapping("/pdfs")
    public ResponseEntity<String> upload(@RequestParam("files") MultipartFile[] pdfNota){
        boolean b = notaService.salvaPdfnoS3(pdfNota);
        return  b? ResponseEntity.ok("PDF(s) Gravado(s) com sucesso!") : ResponseEntity.notFound().build();
    }

    @ApiOperation(value = "Cadastra uma nota")
    @PutMapping()
    public ResponseEntity<String> incluir(@RequestBody NotaFiscalEntity notaFiscalEntity){
        String response= notaService.salvarNota(notaFiscalEntity);
        if(response.equalsIgnoreCase("Nota salva com sucesso!"))
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
       else
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }

    @ApiOperation(value = "Retorna arquivos pdfs da lista de notas")
    @GetMapping("/pdfs")
    public ResponseEntity<ByteArrayResource> downloads(@RequestParam List<String> notaFiscal){
        File file = notaService.downloads(notaFiscal);
        try {
            Path path = Paths.get(file.getAbsolutePath());
            ByteArrayResource resource = new ByteArrayResource(Files.readAllBytes(path));
            return ResponseEntity.ok()
                    .contentType(MediaType.valueOf("application/zip"))
                    .header(HttpHeaders.CONTENT_DISPOSITION,String.format("attachment:filename=\"%s\"", file.getName()))
                    .body(resource);
        } catch (IOException|NullPointerException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @ApiOperation(value = "Retorna notas da lista em formato xls")
    @GetMapping("/excel")
    public ResponseEntity<ByteArrayResource> exportar(NotaFiscalFilter notaFiscalFilter){
        File file = notaService.exportarAll(notaFiscalFilter);
        try {
            Path path = Paths.get(file.getAbsolutePath());
            ByteArrayResource resource = new ByteArrayResource(Files.readAllBytes(path));
            return ResponseEntity.ok()
                    .contentType(MediaType.valueOf("application/vnd.ms-excel"))
                    .header(HttpHeaders.CONTENT_DISPOSITION,"attachment:filename=\""+file.getName()+"\"")
                    .body(resource);
        } catch (IOException e) {
            return ResponseEntity.notFound().build();
        }
    }
}
