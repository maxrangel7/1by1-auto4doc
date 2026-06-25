package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.EstabelecimentoPorUsuarioEntity;
import br.com.onebyone.auto4doc.db.entity.UsuarioEntity;
import br.com.onebyone.auto4doc.db.model.ResponseDTO;
import br.com.onebyone.auto4doc.db.model.ResponseLevel;
import br.com.onebyone.auto4doc.model.EstabelecimentoDTO;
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

    @ApiOperation(
            value = "Lista estabelecimentos",
            notes = "Retorna uma lista paginada com todos os estabelecimentos cadastrados."
    )
    @GetMapping("/estabelecimentos")
    public ResponseEntity<ResponseDTO> getAll(Pageable page) {
        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.INFO)
                .content(service.getAll(page))
                .build();
        return ResponseEntity.ok(response);
    }

    @ApiOperation(
            value = "Consulta estabelecimento por código",
            notes = "Retorna os dados de um estabelecimento a partir do código informado."
    )
    @GetMapping("/estabelecimentos/{codigo}")
    public ResponseEntity<ResponseDTO> getByCodigo(@PathVariable String codigo) {
        ResponseDTO response;
        Optional<EstabelecimentoEntity> result = service.findById(codigo);
        if (result.isEmpty()) {
            response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Nenhum registro encontrado")
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        } else {
            response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .content(service.findById(codigo))
                    .build();
            return ResponseEntity.ok(response);
        }
    }

    @ApiOperation(
            value = "Atualiza estabelecimento",
            notes = "Atualiza as informações do estabelecimento identificado pelo código informado."
    )
    @PutMapping("/estabelecimentos/{codigo}")
    public ResponseEntity<ResponseDTO> update(@PathVariable("codigo") String codigo,
                                              @RequestBody EstabelecimentoDTO estabelecimento,
                                              Authentication authentication) {
        String usuarioName = authentication == null? null : authentication.getName();

        EstabelecimentoEntity updated = service.update(codigo, estabelecimento, usuarioName);
        ResponseDTO response;
        if (updated != null) {
            response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .message("Registro atualizado com sucesso")
                    .content(service.findById(codigo))
                    .build();
            return ResponseEntity.ok(response);
        } else {
            response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Nenhum registro encontrado")
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
    }

    @ApiOperation(
            value = "Lista estabelecimentos da empresa",
            notes = "Retorna uma lista paginada dos estabelecimentos vinculados à empresa informada."
    )
    @GetMapping("/empresas/{codigo}/estabelecimentos")
    public ResponseEntity<ResponseDTO> getEstabelecimentos(@PathVariable String codigo, Pageable page) {
        Page<EstabelecimentoEntity> result = service.getEstabelecimentos(codigo, page);
        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.INFO)
                .content(result)
                .build();
        return ResponseEntity.ok(response);
    }

    @ApiOperation(
            value = "Lista estabelecimentos do usuário logado",
            notes = "Retorna uma lista paginada dos estabelecimentos da empresa associados ao usuário autenticado."
    )
    @GetMapping("/empresas/{codigo}/estabelecimentos/usuarios")
    public ResponseEntity<ResponseDTO> getEstabelecimentosUsuarioLogado(@PathVariable String codigo, Authentication authentication, Pageable page) {
        UsuarioEntity usuarioLogado = (UsuarioEntity) authentication.getPrincipal();
        Page<EstabelecimentoPorUsuarioEntity> result = service.getEstabelecimentosPorUsuario(usuarioLogado.getId(), codigo, page);
        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.INFO)
                .content(result)
                .build();
        return ResponseEntity.ok(response);
    }

    @ApiOperation(
            value = "Lista estabelecimentos por usuário",
            notes = "Retorna uma lista paginada dos estabelecimentos da empresa associados ao usuário informado."
    )
    @GetMapping("/empresas/{codigo}/estabelecimentos/usuarios/{usuario}")
    public ResponseEntity<ResponseDTO> getEstabelecimentosPorUsuario(@PathVariable String codigo, @PathVariable String usuario, Pageable page) {
        Page<EstabelecimentoPorUsuarioEntity> result = service.getEstabelecimentosPorUsuario(Integer.valueOf(usuario), codigo, page);
        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.INFO)
                .content(result)
                .build();
        return ResponseEntity.ok(response);
    }

    @ApiOperation(
            value = "Exporta lista de estabelecimentos para Excel",
            notes = "Gera e realiza o download de um arquivo Excel contendo os estabelecimentos cadastrados ou os estabelecimentos da empresa informada."
    )
    @GetMapping("/estabelecimentos/excel")
    public ResponseEntity<ByteArrayResource> export(@RequestParam(value = "empresa", required = false) String empresa) {
        try {
            List<EstabelecimentoEntity> estabelecimentos;
            if (StringUtils.hasLength(empresa)) {
                estabelecimentos = service.getEstabelecimentos(empresa, Pageable.unpaged()).getContent();
            } else {
                estabelecimentos = service.getAll(Pageable.unpaged()).getContent();
            }
            File file = service.export(estabelecimentos);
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
        } catch (IOException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
}
