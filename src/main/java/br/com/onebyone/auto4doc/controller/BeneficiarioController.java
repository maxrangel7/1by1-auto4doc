package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorPorEmpresaEstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.model.ResponseDTO;
import br.com.onebyone.auto4doc.db.model.ResponseLevel;
import br.com.onebyone.auto4doc.db.repository.EmpresaEstabelecimentoBeneficiarioFilter;
import br.com.onebyone.auto4doc.model.EmpresaEstabelecimentoBeneficiarioDTO;
import br.com.onebyone.auto4doc.model.UpdateEmpresaEstabelecimentoPrestadorDTO;
import br.com.onebyone.auto4doc.service.BeneficiarioService;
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
import java.util.List;
import java.util.Optional;

@Api(value = "Beneficiarios")
@RestController
@CrossOrigin(origins = "*")
@RequestMapping(value = "/beneficiarios")
public class BeneficiarioController {
    private static final String RECORD_NOT_FOUND = "Nenhum registro encontrado.";

    private final BeneficiarioService beneficiarioService;

    public BeneficiarioController(BeneficiarioService beneficiarioService) {
        this.beneficiarioService = beneficiarioService;
    }

    @ApiOperation(
            value = "Lista todos os beneficiarios",
            notes = "Retorna uma lista paginada com todos os beneficiarios cadastrados."
    )
    @GetMapping("/all")
    public ResponseEntity<ResponseDTO> getAll(Pageable page) {
        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.INFO)
                .content(beneficiarioService.getAll(page))
                .build();
        return ResponseEntity.ok(response);
    }

    @ApiOperation(
            value = "Consulta beneficiario por código (cpf/cnpj)",
            notes = "Retorna os dados de um beneficiario a partir do código informado."
    )
    @GetMapping("/{codigo}")
    public ResponseEntity<ResponseDTO> getByCodigo(@PathVariable String codigo) {
        Optional<AgenteEntity> result = beneficiarioService.findById(codigo);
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
            value = "Lista beneficiarios por empresa",
            notes = "Retorna todos os beneficiarios vinculados à empresa informada."
    )
    @GetMapping("/empresa/{empresa}")
    public ResponseEntity<ResponseDTO> findByEmpresa(
            @PathVariable  String empresa) {
        ResponseDTO response;
        try {
            List<EmpresaEstabelecimentoBeneficiarioDTO> beneficiarios = beneficiarioService.findByEmpresa(empresa);
            response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .content(beneficiarios)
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
            value = "Lista beneficiarios por estabelecimento",
            notes = "Retorna todos os beneficiarios vinculados ao estabelecimento informado."
    )
    @GetMapping("/empresa/{empresa}/estabelecimento/{estabelecimento}")
    public ResponseEntity<ResponseDTO> findByEmpresaAndEstabelecimento(
            @PathVariable  String empresa,
            @PathVariable  String estabelecimento) {
        ResponseDTO response;
        try {
            List<EmpresaEstabelecimentoBeneficiarioDTO> beneficiarios = beneficiarioService.findByEmpresaAndEstabelecimento(empresa, estabelecimento);
            response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .content(beneficiarios)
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
            value = "Consulta beneficiarios com paginação",
            notes = "Retorna uma lista paginada de beneficiarios utilizando os filtros informados."
    )
    @GetMapping
    public ResponseEntity<ResponseDTO> getBeneficiarioByEmpresaEstabelecimento(
            @RequestParam("empresa") String empresa,
            @RequestParam(value = "estabelecimento", required = false) String estabelecimento,
            @RequestParam(value = "beneficiario", required = false) String beneficiario,
            Pageable page) {
        ResponseDTO response;
        try {
            Page<PrestadorPorEmpresaEstabelecimentoEntity> beneficiarios = beneficiarioService.getBeneficiarioByEmpresaEstabelecimento(empresa, estabelecimento, beneficiario, page);
            response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .content(beneficiarios)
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
            value = "Consulta beneficiarios sem paginação",
            notes = "Retorna todos os beneficiarios da empresa e estabelecimento informados sem aplicar paginação."
    )
    @GetMapping("/nopaging")
    public ResponseEntity<ResponseDTO> getBeneficiarioByEmpresaEstabelecimento(
            @RequestParam("empresa") String empresa,
            @RequestParam(value = "estabelecimento", required = false) String estabelecimento) {
        System.out.println("empresa=" + empresa);
        System.out.println("estabelecimento=" + estabelecimento);
        ResponseDTO response;
        try {
            List<EmpresaEstabelecimentoBeneficiarioDTO> beneficiarios = beneficiarioService.listByEmpresaAndEstabelecimento(empresa, estabelecimento);
            System.out.println("Quantidade: " + beneficiarios.size());
            response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .content(beneficiarios)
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
            value = "Atualiza beneficiario",
            notes = "Atualiza as informações do beneficiario identificado pelo código informado."
    )
    @PutMapping("/{codigo}")
    public ResponseEntity<ResponseDTO> updateBeneficiarioByEmpresaEstabelecimento(
            @PathVariable("codigo") String codigo,
            @RequestBody UpdateEmpresaEstabelecimentoPrestadorDTO update) {
        PrestadorPorEmpresaEstabelecimentoEntity updated = beneficiarioService.updateBeneficiarioPorEmpresaEstabelecimento(codigo, update);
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
            value = "Exporta lista de beneficiarios para Excel",
            notes = "Gera um arquivo Excel contendo os beneficiarios encontrados pelos filtros informados."
    )
    @GetMapping("/excel")
    public ResponseEntity<ByteArrayResource> exportBeneficiarioByEmpresaEstabelecimento(
            @RequestParam("empresa") String empresa,
            @RequestParam(value = "estabelecimento", required = false) String estabelecimento,
            @RequestParam(value = "beneficiario", required = false) String beneficiario) {
        List<PrestadorPorEmpresaEstabelecimentoEntity> beneficiarioList =
                beneficiarioService.getBeneficiarioByEmpresaEstabelecimento(empresa, estabelecimento, beneficiario, Pageable.unpaged())
                        .getContent();
        if (beneficiarioList.isEmpty()) {
            // No data
            return ResponseEntity.notFound().build();
        }

        try {
            File file = beneficiarioService.exportByEmpresaEstabelecimento(beneficiarioList);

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
            value = "Pesquisa beneficiarios",
            notes = "Realiza uma pesquisa paginada de beneficiarios utilizando filtros avançados."
    )
    @GetMapping("/search")
    public ResponseEntity<ResponseDTO> search(EmpresaEstabelecimentoBeneficiarioFilter filter, Pageable pageable) {
        Optional<Page<EmpresaEstabelecimentoBeneficiarioDTO>> beneficiarioPorEmpresaEstabelecimentoEntityPage =
                Optional.ofNullable(beneficiarioService.search(filter, pageable));
        if(beneficiarioPorEmpresaEstabelecimentoEntityPage.isEmpty()) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message(RECORD_NOT_FOUND)
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.INFO)
                .content(beneficiarioPorEmpresaEstabelecimentoEntityPage.get())
                .build();
        return ResponseEntity.ok(response);
    }
}
