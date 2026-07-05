package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorPorEmpresaEstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.model.ResponseDTO;
import br.com.onebyone.auto4doc.db.model.ResponseLevel;
import br.com.onebyone.auto4doc.db.repository.EmpresaEstabelecimentoPrestadorFilter;
import br.com.onebyone.auto4doc.model.EmpresaEstabelecimentoPrestadorDTO;
import br.com.onebyone.auto4doc.model.UpdateEmpresaEstabelecimentoPrestadorDTO;
import br.com.onebyone.auto4doc.service.FornecedorService;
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

@Api(value = "Fornecedores")
@RestController
@CrossOrigin(origins = "*")
@RequestMapping(value = "/fornecedores")
public class FornecedorController {
    private static final String RECORD_NOT_FOUND = "Nenhum registro encontrado.";

    private final FornecedorService fornecedorService;

    public FornecedorController(FornecedorService fornecedorService) {
        this.fornecedorService = fornecedorService;
    }

    @ApiOperation(
            value = "Lista todos os fornecedores",
            notes = "Retorna uma lista paginada com todos os fornecedores cadastrados."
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
                .content(fornecedorService.getAll(page))
                .build();
        return ResponseEntity.ok(response);
    }

    @ApiOperation(
            value = "Consulta fornecedor por código (cpf/cnpj)",
            notes = "Retorna os dados de um fornecedor a partir do código informado."
    )
    @GetMapping("/{codigo}")
    public ResponseEntity<ResponseDTO> getByCodigo(

            @ApiParam(
                    value = "Código identificador do fornecedor",
                    example = "12345678",
                    required = true
            )
            @PathVariable
            String codigo) {
        Optional<AgenteEntity> result = fornecedorService.findById(codigo);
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
            value = "Lista fornecedores por empresa",
            notes = "Retorna todos os fornecedores vinculados à empresa informada."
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
            List<EmpresaEstabelecimentoPrestadorDTO> fornecedores = fornecedorService.findByEmpresa(empresa);
            response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .content(fornecedores)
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
            value = "Lista fornecedores por estabelecimento",
            notes = "Retorna todos os fornecedores vinculados ao estabelecimento informado."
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
            List<EmpresaEstabelecimentoPrestadorDTO> fornecedores = fornecedorService.findByEmpresaAndEstabelecimento(empresa, estabelecimento);
            response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .content(fornecedores)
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
            value = "Consulta fornecedores com paginação",
            notes = "Retorna uma lista paginada de fornecedores utilizando os filtros informados."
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
    public ResponseEntity<ResponseDTO> getFornecedorByEmpresaEstabelecimento(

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
                    value = "Código do fornecedor",
                    example = "150"
            )
            @RequestParam(value = "fornecedor", required = false)
            String fornecedor,

            @ApiIgnore Pageable page) {
        ResponseDTO response;
        try {
            Page<PrestadorPorEmpresaEstabelecimentoEntity> fornecedores = fornecedorService.getPrestadorByEmpresaEstabelecimento(empresa, estabelecimento, fornecedor, page);
            response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .content(fornecedores)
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
            value = "Consulta fornecedores sem paginação",
            notes = "Retorna todos os fornecedores da empresa e estabelecimento informados sem aplicar paginação."
    )
    @GetMapping("/nopaging")
    public ResponseEntity<ResponseDTO> getFornecedorByEmpresaEstabelecimento(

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
            List<EmpresaEstabelecimentoPrestadorDTO> fornecedores = fornecedorService.listByEmpresaAndEstabelecimento(empresa, estabelecimento);
            response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .content(fornecedores)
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
            value = "Atualiza fornecedor",
            notes = "Atualiza as informações do fornecedor identificado pelo código informado."
    )
    @PutMapping("/{codigo}")
    public ResponseEntity<ResponseDTO> updateFornecedorByEmpresaEstabelecimento(

            @ApiParam(
                    value = "Código identificador do fornecedor",
                    example = "150",
                    required = true
            )
            @PathVariable("codigo")
            String codigo,

            @RequestBody
            UpdateEmpresaEstabelecimentoPrestadorDTO update) {
        PrestadorPorEmpresaEstabelecimentoEntity updated = fornecedorService.updatePrestadorPorEmpresaEstabelecimento(codigo, update);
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
            value = "Exporta lista de fornecedores para Excel",
            notes = "Gera um arquivo Excel contendo os fornecedores encontrados pelos filtros informados."
    )
    @GetMapping("/excel")
    public ResponseEntity<ByteArrayResource> exportFornecedorByEmpresaEstabelecimento(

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
                    value = "Código do fornecedor",
                    example = "150"
            )
            @RequestParam(value = "fornecedor", required = false)
            String fornecedor) {
        List<PrestadorPorEmpresaEstabelecimentoEntity> fornecedorList =
                fornecedorService.getPrestadorByEmpresaEstabelecimento(empresa, estabelecimento, fornecedor, Pageable.unpaged())
                        .getContent();
        if (fornecedorList.isEmpty()) {
            // No data
            return ResponseEntity.notFound().build();
        }

        try {
            File file = fornecedorService.exportByEmpresaEstabelecimento(fornecedorList);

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
            value = "Pesquisa fornecedores",
            notes = "Realiza uma pesquisa paginada de fornecedores utilizando filtros avançados."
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
        Optional<Page<EmpresaEstabelecimentoPrestadorDTO>> fornecedorPorEmpresaEstabelecimentoEntityPage =
                Optional.ofNullable(fornecedorService.search(filter, pageable));
        if(fornecedorPorEmpresaEstabelecimentoEntityPage.isEmpty()) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message(RECORD_NOT_FOUND)
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.INFO)
                .content(fornecedorPorEmpresaEstabelecimentoEntityPage.get())
                .build();
        return ResponseEntity.ok(response);
    }
}
