package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorPorEmpresaEstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.model.ResponseDTO;
import br.com.onebyone.auto4doc.db.model.ResponseLevel;
import br.com.onebyone.auto4doc.db.repository.EmpresaEstabelecimentoPrestadorFilter;
import br.com.onebyone.auto4doc.model.EmpresaEstabelecimentoPrestadorDTO;
import br.com.onebyone.auto4doc.model.UpdateEmpresaEstabelecimentoPrestadorDTO;
import br.com.onebyone.auto4doc.service.ArrecadadorService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import springfox.documentation.annotations.ApiIgnore;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Optional;

@Api(value = "Arrecadadores")
@RestController
@CrossOrigin(origins = "*")
@RequestMapping(value = "/arrecadadores")
public class ArrecadadorController {
    private static final String RECORD_NOT_FOUND = "Nenhum registro encontrado.";

    private final ArrecadadorService arrecadadorService;

    public ArrecadadorController(ArrecadadorService arrecadadorService) {
        this.arrecadadorService = arrecadadorService;
    }

    @ApiOperation(
            value = "Lista todos os arrecadadores",
            notes = "Retorna uma lista paginada com todos os arrecadadores cadastrados."
    )
    @ApiImplicitParams({
            @ApiImplicitParam(
                    name = "page",
                    value = "Número da página",
                    dataType = "integer",
                    paramType = "query",
                    example = "0"
            ),
            @ApiImplicitParam(
                    name = "size",
                    value = "Quantidade de registros por página",
                    dataType = "integer",
                    paramType = "query",
                    example = "10"
            ),
            @ApiImplicitParam(
                    name = "sort",
                    value = "Campo e direção da ordenação. Exemplo: nome,asc",
                    dataType = "string",
                    paramType = "query"
            )
    })
    @GetMapping("/all")
    public ResponseEntity<ResponseDTO> getAll(
            @ApiIgnore Pageable page) {
        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.INFO)
                .content(arrecadadorService.getAll(page))
                .build();
        return ResponseEntity.ok(response);
    }

    @ApiOperation(
            value = "Consulta arrecadador por código (cpf/cnpj)",
            notes = "Retorna os dados de um arrecadador a partir do código informado."
    )
    @GetMapping("/{codigo}")
    public ResponseEntity<ResponseDTO> getByCodigo(

            @ApiParam(
                    value = "Código identificador do arrecadador",
                    example = "12345678",
                    required = true
            )
            @PathVariable
            String codigo) {
        Optional<AgenteEntity> result = arrecadadorService.findById(codigo);
        ResponseDTO response;
        if (result.isEmpty()) {
            response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Erro ao obter dados")
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        } else {
            response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .content(result.get())
                    .build();
            return ResponseEntity.ok(response);
        }
    }

    @ApiOperation(
            value = "Lista arrecadadores por empresa",
            notes = "Retorna todos os arrecadadores vinculados à empresa informada."
    )
    @GetMapping("/empresa/{empresa}")
    public ResponseEntity<ResponseDTO> findByEmpresa(

            @ApiParam(
                    value = "Código da empresa",
                    example = "12345678",
                    required = true
            )
            @PathVariable
            String empresa) {
        ResponseDTO response;
        try {
            List<EmpresaEstabelecimentoPrestadorDTO> arrecadadores = arrecadadorService.findByEmpresa(empresa);
            response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .content(arrecadadores)
                    .build();
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Erro ao obter dados")
                    .build();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @ApiOperation(
            value = "Lista arrecadadores por estabelecimento",
            notes = "Retorna todos os arrecadadores vinculados ao estabelecimento informado."
    )
    @GetMapping("/empresa/{empresa}/estabelecimento/{estabelecimento}")
    public ResponseEntity<ResponseDTO> findByEmpresaAndEstabelecimento(

            @ApiParam(
                    value = "Código da empresa",
                    example = "12345678",
                    required = true
            )
            @PathVariable
            String empresa,

            @ApiParam(
                    value = "CNPJ do estabelecimento",
                    example = "12345678000199",
                    required = true
            )
            @PathVariable
            String estabelecimento) {
        ResponseDTO response;
        try {
            List<EmpresaEstabelecimentoPrestadorDTO> arrecadadores = arrecadadorService.findByEmpresaAndEstabelecimento(empresa, estabelecimento);
            response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .content(arrecadadores)
                    .build();
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Erro ao obter dados")
                    .build();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @ApiOperation(
            value = "Consulta arrecadadores com paginação",
            notes = "Retorna uma lista paginada de arrecadadores utilizando os filtros informados."
    )
    @ApiImplicitParams({
            @ApiImplicitParam(
                    name = "page",
                    value = "Número da página",
                    dataType = "integer",
                    paramType = "query",
                    example = "0"
            ),
            @ApiImplicitParam(
                    name = "size",
                    value = "Quantidade de registros por página",
                    dataType = "integer",
                    paramType = "query",
                    example = "10"
            ),
            @ApiImplicitParam(
                    name = "sort",
                    value = "Campo e direção da ordenação. Exemplo: nome,asc",
                    dataType = "string",
                    paramType = "query"
            )
    })
    @GetMapping
    public ResponseEntity<ResponseDTO> getArrecadadorByEmpresaEstabelecimento(

            @ApiParam(
                    value = "Código da empresa",
                    example = "12345678",
                    required = true
            )
            @RequestParam("empresa")
            String empresa,

            @ApiParam(
                    value = "CNPJ do estabelecimento",
                    example = "12345678000199"
            )
            @RequestParam(value = "estabelecimento", required = false)
            String estabelecimento,

            @ApiParam(
                    value = "Código do arrecadador",
                    example = "150"
            )
            @RequestParam(value = "arrecadador", required = false)
            String arrecadador,

            @ApiIgnore Pageable page) {
        ResponseDTO response;
        try {
            Page<PrestadorPorEmpresaEstabelecimentoEntity> arrecadadores = arrecadadorService.getPrestadorByEmpresaEstabelecimento(empresa, estabelecimento, arrecadador, page);
            response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .content(arrecadadores)
                    .build();
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Erro ao obter dados")
                    .build();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @ApiOperation(
            value = "Consulta arrecadadores sem paginação",
            notes = "Retorna todos os arrecadadores da empresa e estabelecimento informados sem aplicar paginação."
    )
    @GetMapping("/nopaging")
    public ResponseEntity<ResponseDTO> getArrecadadorByEmpresaEstabelecimento(

            @ApiParam(
                    value = "Código da empresa",
                    example = "12345678",
                    required = true
            )
            @RequestParam("empresa")
            String empresa,

            @ApiParam(
                    value = "CNPJ do estabelecimento",
                    example = "12345678000199"
            )
            @RequestParam(value = "estabelecimento", required = false)
            String estabelecimento) {
        ResponseDTO response;
        try {
            List<EmpresaEstabelecimentoPrestadorDTO> arrecadadores = arrecadadorService.listByEmpresaAndEstabelecimento(empresa, estabelecimento);
            response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .content(arrecadadores)
                    .build();
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Erro ao obter dados")
                    .build();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @ApiOperation(
            value = "Atualiza arrecadador",
            notes = "Atualiza as informações do arrecadador identificado pelo código informado."
    )
    @PutMapping("/{codigo}")
    public ResponseEntity<ResponseDTO> updateArrecadadorByEmpresaEstabelecimento(

            @ApiParam(
                    value = "Código identificador do arrecadador",
                    example = "150",
                    required = true
            )
            @PathVariable("codigo")
            String codigo,

            @RequestBody
            UpdateEmpresaEstabelecimentoPrestadorDTO update) {
        PrestadorPorEmpresaEstabelecimentoEntity updated = arrecadadorService.updatePrestadorPorEmpresaEstabelecimento(codigo, update);
        ResponseDTO response;
        if (updated != null) {
            response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .message("Registro atualizado com sucesso")
                    .content(updated)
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
            value = "Exporta lista de arrecadadores para Excel",
            notes = "Gera um arquivo Excel contendo os arrecadadores encontrados pelos filtros informados."
    )
    @GetMapping("/excel")
    public ResponseEntity<ByteArrayResource> exportArrecadadorByEmpresaEstabelecimento(

            @ApiParam(
                    value = "Código da empresa",
                    example = "12345678",
                    required = true
            )
            @RequestParam("empresa")
            String empresa,

            @ApiParam(
                    value = "CNPJ do estabelecimento",
                    example = "12345678000199"
            )
            @RequestParam(value = "estabelecimento", required = false)
            String estabelecimento,

            @ApiParam(
                    value = "Código do arrecadador",
                    example = "150"
            )
            @RequestParam(value = "arrecadador", required = false)
            String arrecadador) {
        List<PrestadorPorEmpresaEstabelecimentoEntity> arrecadadorList =
                arrecadadorService.getPrestadorByEmpresaEstabelecimento(empresa, estabelecimento, arrecadador, Pageable.unpaged())
                        .getContent();
        if (arrecadadorList.isEmpty()) {
            // No data
            return ResponseEntity.notFound().build();
        }

        try {
            File file = arrecadadorService.exportByEmpresaEstabelecimento(arrecadadorList);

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
            // No data
            return ResponseEntity.notFound().build();
        } catch (IOException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @ApiOperation(
            value = "Pesquisa arrecadadores",
            notes = "Realiza uma pesquisa paginada de arrecadadores utilizando filtros avançados."
    )
    @ApiImplicitParams({
            @ApiImplicitParam(
                    name = "page",
                    value = "Número da página",
                    dataType = "integer",
                    paramType = "query",
                    example = "0"
            ),
            @ApiImplicitParam(
                    name = "size",
                    value = "Quantidade de registros por página",
                    dataType = "integer",
                    paramType = "query",
                    example = "10"
            ),
            @ApiImplicitParam(
                    name = "sort",
                    value = "Campo e direção da ordenação. Exemplo: nome,asc",
                    dataType = "string",
                    paramType = "query"
            )
    })
    @GetMapping("/search")
    public ResponseEntity<ResponseDTO> search(
            EmpresaEstabelecimentoPrestadorFilter filter,
            @ApiIgnore Pageable pageable) {
        Optional<Page<EmpresaEstabelecimentoPrestadorDTO>> arrecadadorPorEmpresaEstabelecimentoEntityPage =
                Optional.ofNullable(arrecadadorService.search(filter, pageable));
        if(arrecadadorPorEmpresaEstabelecimentoEntityPage.isEmpty()) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message(RECORD_NOT_FOUND)
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.INFO)
                .content(arrecadadorPorEmpresaEstabelecimentoEntityPage.get())
                .build();
        return ResponseEntity.ok(response);
    }
}
