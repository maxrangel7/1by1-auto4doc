package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.EstabelecimentoPorUsuarioEntity;
import br.com.onebyone.auto4doc.db.entity.UsuarioEntity;
import br.com.onebyone.auto4doc.service.EstabelecimentoService;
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
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Optional;

@Api(value = "Estabelecimentos")
@RestController
@CrossOrigin(origins = "*")
public class EstabelecimentoController {
    private final EstabelecimentoService service;

    public EstabelecimentoController(EstabelecimentoService service) {
        this.service = service;
    }

    @GetMapping("/estabelecimentos")
    public ResponseEntity<Page<EstabelecimentoEntity>> getAll(Pageable page) {
        return new ResponseEntity<>(service.getAll(page), HttpStatus.OK);
    }

    @GetMapping("/estabelecimentos/{codigo}")
    public ResponseEntity<EstabelecimentoEntity> getByCodigo(@PathVariable String codigo) {
        Optional<EstabelecimentoEntity> result = service.findByDocumento(codigo);
        return result.map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/estabelecimentos/{codigo}")
    public ResponseEntity<EstabelecimentoEntity> update(@PathVariable("codigo") String codigo,
                                                        @RequestBody EstabelecimentoPorUsuarioEntity estabelecimento) {
        EstabelecimentoEntity updated = service.update(codigo, estabelecimento);
        return updated != null ? ResponseEntity.ok().body(updated) : ResponseEntity.notFound().build();
    }

    @GetMapping("/empresas/{codigo}/estabelecimentos")
    public ResponseEntity<Page<EstabelecimentoEntity>> getEstabelecimentos(@PathVariable String codigo, Pageable page) {
        Page<EstabelecimentoEntity> result = service.getEstabelecimentos(codigo, page);
        return new ResponseEntity<>(result, (result == null || result.isEmpty()) ? HttpStatus.NO_CONTENT : HttpStatus.OK);
    }

    @GetMapping("/empresas/{codigo}/estabelecimentos/usuarios")
    public ResponseEntity<Page<EstabelecimentoPorUsuarioEntity>> getEstabelecimentosUsuarioLogado(@PathVariable String codigo, Authentication authentication, Pageable page) {
        UsuarioEntity usuarioLogado = (UsuarioEntity) authentication.getPrincipal();
        Page<EstabelecimentoPorUsuarioEntity> result = service.getEstabelecimentosPorUsuario(usuarioLogado.getId(), codigo, page);
        return new ResponseEntity<>(result, (result == null || result.isEmpty()) ? HttpStatus.NO_CONTENT : HttpStatus.OK);
    }

    @GetMapping("/empresas/{codigo}/estabelecimentos/usuarios/{usuario}")
    public ResponseEntity<Page<EstabelecimentoPorUsuarioEntity>> getEstabelecimentosPorUsuario(@PathVariable String codigo, @PathVariable String usuario, Pageable page) {
        Page<EstabelecimentoPorUsuarioEntity> result = service.getEstabelecimentosPorUsuario(Integer.valueOf(usuario), codigo, page);
        return new ResponseEntity<>(result, (result == null || result.isEmpty()) ? HttpStatus.NO_CONTENT : HttpStatus.OK);
    }

    @ApiOperation(value = "Retornar lista de estabelecimentos em formato xlsx")
    @GetMapping({
            "/estabelecimentos/excel",
            "/empresas/{codigo}/estabelecimentos/excel",
    })
    public ResponseEntity<ByteArrayResource> export(@PathVariable(required = false) String codigo) {
        try {
            List<EstabelecimentoEntity> estabelecimentos;
            if (StringUtils.hasLength(codigo)) {
                estabelecimentos = service.getEstabelecimentos(codigo, Pageable.unpaged()).getContent();
            } else {
                estabelecimentos = service.getAll(Pageable.unpaged()).getContent();
            }
            File file = service.export(estabelecimentos);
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
}
