package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.UsuarioEntity;
import br.com.onebyone.auto4doc.db.model.ResponseDTO;
import br.com.onebyone.auto4doc.db.model.ResponseLevel;
import br.com.onebyone.auto4doc.db.model.UsuarioAlteraSenhaDTO;
import br.com.onebyone.auto4doc.db.model.UsuarioDTO;
import br.com.onebyone.auto4doc.exception.UsuarioException;
import br.com.onebyone.auto4doc.service.UsuarioService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Slf4j
@Api(value = "Usuarios")
@RestController
@CrossOrigin(origins = "*")
@RequestMapping(value = "/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @ApiOperation(value = "Cadastrar novo usuario no sistema")
    @PostMapping()
    public ResponseEntity<ResponseDTO> criarUsuario(@RequestBody UsuarioEntity usuario) {
        try {
            UsuarioEntity usuarioPersistido = usuarioService.criaUsuario(usuario);
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Registro criado com sucesso")
                    .content(usuarioPersistido)
                    .build();
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error(e.getMessage());
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Erro não esperado")
                    .build();
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @ApiOperation(value = "Cadastrar novo usuario no sistema")
    @PostMapping("/externo")
    public ResponseEntity<?> criarUsuarioExterno(@RequestBody UsuarioEntity usuario) {
        try {
            UsuarioEntity usuarioExterno = usuarioService.criaUsuarioExterno(usuario);
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .message("Registro criado com sucesso")
                    .content(usuarioExterno)
                    .build();
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error(e.getMessage());
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Erro não esperado")
                    .build();
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(response);
        }
    }

    @ApiOperation(value = "Alterar usuario no sistema")
    @PutMapping("/{id}")
    public ResponseEntity<?> alterarUsuario(@PathVariable Integer id, @RequestBody UsuarioEntity usuario) {
        try {
            UsuarioEntity usuarioAlterado = usuarioService.alteraUsuario(id, usuario);
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .message("Registro alterado com sucesso")
                    .content(usuarioAlterado)
                    .build();
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error(e.getMessage());
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Erro não esperado")
                    .build();
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(response);
        }
    }


    @ApiOperation(value = "Buscar pelo id do usuario")
    @GetMapping("/{id}")
    public ResponseEntity<ResponseDTO> getById(@PathVariable Integer id) {
        UsuarioEntity result = usuarioService.findById(id);
        if (result == null) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Nenhum registro encontrado")
                    .build();
            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(response);
        }
        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.INFO)
                .content(result)
                .build();
        return ResponseEntity.ok(response);
    }


    @ApiOperation(value = "Listar usuarios do sistemas")
    @GetMapping()
    public ResponseEntity<ResponseDTO> listaUsuarios(@RequestParam(value = "filter", required = false) String filter, Pageable pageable) {
        try {
            Page<UsuarioEntity> usuarios = usuarioService.listaUsuarios(filter, pageable);
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .content(usuarios)
                    .build();
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error(e.getMessage());
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Erro não esperado")
                    .build();
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(response);
        }
    }

    @ApiOperation(value = "Listar usuarios da empresa")
    @GetMapping("/empresas/{codigo}")
    public ResponseEntity<ResponseDTO> listaUsuariosEmpresa(@PathVariable String codigo, Pageable pageable) {
        try {
            Page<UsuarioEntity> usuarios = usuarioService.listaUsuariosEmpresa(codigo, pageable);
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .content(usuarios)
                    .build();
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error(e.getMessage());
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Erro não esperado")
                    .build();
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(response);
        }
    }

    @ApiOperation(value = "Apagar usuario do sistema")
    @DeleteMapping()
    //    @RolesAllowed("ADMIN")
    public ResponseEntity<ResponseDTO> apagaUsuario(@RequestParam(value = "email") String email) {
        try {
            usuarioService.apagaUsuario(email);
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .message("Registro removido com sucesso")
                    .build();
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error(e.getMessage());
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Erro não esperado")
                    .build();
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(response);
        }
    }

    @ApiOperation(value = "Retornar lista de usuários em formato xlsx")
    @GetMapping("/excel")
    public ResponseEntity<?> export(@RequestParam(value = "empresa", required = false) String empresa) {
        try {
            File file = usuarioService.exportByEmpresa(empresa);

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
            throw new IOException("Nenhum registro encontrado");
        } catch (IOException e) {
            log.error(e.getMessage());
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Nenhum registro encontrado")
                    .build();
            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(response);
        } catch (Exception e) {
            log.error(e.getMessage());
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Erro não esperado")
                    .build();
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(response);
        }
    }

    @ApiOperation(value = "Obter usuário logado no sistema")
    @GetMapping("/me")
    public ResponseEntity<ResponseDTO> getUsuarioLogado(Authentication authentication) {
        try {
            UsuarioEntity usuario = usuarioService.findByEmail(authentication.getName());
            if (usuario == null) {
                ResponseDTO response = ResponseDTO.builder()
                        .level(ResponseLevel.ERROR)
                        .message("Nenhum registro encontrado")
                        .build();
                return ResponseEntity
                        .status(HttpStatus.NOT_FOUND)
                        .body(response);
            }
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .content(usuario)
                    .build();
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error(e.getMessage());
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Erro não esperado")
                    .build();
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(response);
        }
    }

    @ApiOperation(value = "Redefinir senha do usuário")
    @PostMapping("/esqueceu-senha")
    public ResponseEntity<ResponseDTO> resetPassword(@RequestBody UsuarioDTO usuario) {
        try {
            usuarioService.resetPassword(usuario.getEmail());
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .message("Registro alterado com sucesso")
                    .build();
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error(e.getMessage());
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Erro não esperado")
                    .build();
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(response);
        }
    }

    @ApiOperation(value = "Alterar senha do usuário")
    @PutMapping("/altera-senha")
    public ResponseEntity<?> changePassword(Authentication authentication, @RequestBody UsuarioAlteraSenhaDTO alteraSenha) {
        try {
            UsuarioEntity usuario = usuarioService.findByEmail(authentication.getName());
            //TODO **sugestão** remover esse ponto, não fazer nada quando não houver usuário.
            if (usuario == null) {
                ResponseDTO response = ResponseDTO.builder()
                        .level(ResponseLevel.ERROR)
                        .message("Nenhum registro encontrado")
                        .build();
                return ResponseEntity
                        .status(HttpStatus.NOT_FOUND)
                        .body(response);
            }
            UsuarioEntity usuarioAlterado = usuarioService.changePassword(usuario, alteraSenha.getSenhaAtual(), alteraSenha.getNovaSenha());
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .message("Registro alterado com sucesso")
                    .content(usuarioAlterado)
                    .build();
            return ResponseEntity
                    .ok(response);
        } catch (UsuarioException e) {
            log.error(e.getMessage());
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message(e.getMessage())
                    .build();
            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body(response);
        } catch (Exception e) {
            log.error(e.getMessage());
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Erro não esperado")
                    .build();
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(response);
        }
    }

}
