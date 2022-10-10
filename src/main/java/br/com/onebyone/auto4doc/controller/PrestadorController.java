package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.db.entity.UsuarioEntity;
import br.com.onebyone.auto4doc.service.PrestadorService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
import java.util.Optional;

@Api(value = "Prestadores")
@RestController
@CrossOrigin(origins = "*")
public class PrestadorController {
    private final PrestadorService service;

    public PrestadorController(PrestadorService service) {
        this.service = service;
    }

    @GetMapping("/prestadores")
    public ResponseEntity<Page<PrestadorEntity>> getAll(Pageable page) {
        return new ResponseEntity<>(service.getAll(page), HttpStatus.OK);
    }

    @ApiOperation(value = "Cadastrar novo usuario no sistema")
    @PostMapping("/prestadores/usuarios")
    public ResponseEntity criarUsuarioExterno(@RequestBody UsuarioEntity usuario){
        try {
            UsuarioEntity usuarioExterno = service.criaUsuarioExterno(usuario);
            return ResponseEntity.ok(usuarioExterno);
        } catch (Exception e){
            // return ResponseEntity.internalServerError().build();
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(e.toString());
        }
    }

    @ApiOperation(value = "Retornar lista de prestadores em formato xlsx")
    @GetMapping("/prestadores/excel")
    public ResponseEntity<ByteArrayResource> export() {
        try {
            File file = service.export(service.getAll(Pageable.unpaged()).getContent());
            Path path = Paths.get(file.getAbsolutePath());
            ByteArrayResource resource = new ByteArrayResource(Files.readAllBytes(path));

            HttpHeaders httpHeaders = new HttpHeaders();
            httpHeaders.add(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS,"Content-Disposition");
            httpHeaders.add(HttpHeaders.CONTENT_DISPOSITION,"attachment;filename=\""+file.getName()+"\"");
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

    @GetMapping("/prestadores/{codigo}")
    public ResponseEntity<PrestadorEntity> getByCodigo(@PathVariable String codigo) {
        Optional<PrestadorEntity> result = service.findByDocumento(codigo);
        return result.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PutMapping("/prestadores/{codigo}")
    public ResponseEntity<PrestadorEntity> update(@PathVariable("codigo") String codigo,
                                                  @RequestBody PrestadorEntity prestador) {
        PrestadorEntity updated = service.update(codigo, prestador);
        return updated != null? ResponseEntity.ok().body(updated) : ResponseEntity.notFound().build();
    }
}
