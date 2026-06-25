package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.UsuarioEntity;
import br.com.onebyone.auto4doc.db.entity.UsuarioPorEmpresaEntity;
import br.com.onebyone.auto4doc.db.model.ResponseDTO;
import br.com.onebyone.auto4doc.db.model.ResponseLevel;
import br.com.onebyone.auto4doc.db.repository.UsuarioPorEmpresaFilter;
import br.com.onebyone.auto4doc.exception.UsuarioException;
import br.com.onebyone.auto4doc.model.UsuarioAlteraSenhaDTO;
import br.com.onebyone.auto4doc.model.UsuarioDTO;
import br.com.onebyone.auto4doc.model.UsuarioExternoDTO;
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
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Slf4j
@Api(value = "Usuarios")
@RestController
@CrossOrigin(origins = "*")
@RequestMapping(value = "/usuarios")
public class UsuarioController {
    private static final String UNEXPECTED_ERROR = "Erro não esperado.";
    private static final String CREATED_SUCCESS = "Registro criado com sucesso.";
    private static final String CHANGED_SUCCESS = "Registro alterado com sucesso.";
    private static final String NO_RECORD_FOUND = "Nenhum registro encontrado.";
    private static final String REQUEST_SENT_SUCCESSFULLY = "Solicitação enviada com sucesso.";

    private final UsuarioService usuarioService;

    UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @ApiOperation(
            value = "Cadastra usuário",
            notes = "Cria um novo usuário interno no sistema."
    )
    @PostMapping()
    public ResponseEntity<ResponseDTO> criarUsuario(@RequestBody UsuarioDTO usuario) {
        try {
            UsuarioEntity usuarioPersistido = usuarioService.criaUsuario(usuario);
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .message(CREATED_SUCCESS)
                    .content(usuarioPersistido)
                    .build();
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error(e.getMessage());
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message(e.getMessage())
                    .build();
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @ApiOperation(
            value = "Cadastra usuário externo",
            notes = "Cria um novo usuário externo e realiza os vínculos necessários para acesso ao sistema."
    )
    @PostMapping("/externo")
    public ResponseEntity<ResponseDTO> criarUsuarioExterno(@RequestBody UsuarioExternoDTO usuario) {
        try {
            UsuarioEntity usuarioExterno = usuarioService.criaUsuarioExterno(usuario);
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .message(CREATED_SUCCESS)
                    .content(usuarioExterno)
                    .build();
            return ResponseEntity.ok(response);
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
                    .message(UNEXPECTED_ERROR)
                    .build();
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(response);
        }
    }

    @ApiOperation(
            value = "Atualiza usuário",
            notes = "Atualiza os dados cadastrais do usuário informado."
    )
    @PutMapping("/{id}")
    public ResponseEntity<ResponseDTO> alterarUsuario(@PathVariable Integer id, @RequestBody UsuarioDTO usuario) {
        try {
            UsuarioEntity usuarioAlterado = usuarioService.alteraUsuario(id, usuario);
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .message(CHANGED_SUCCESS)
                    .content(usuarioAlterado)
                    .build();
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error(e.getMessage());
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message(UNEXPECTED_ERROR)
                    .build();
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(response);
        }
    }

    @ApiOperation(
            value = "Atualiza usuário externo",
            notes = "Atualiza os dados de um usuário externo."
    )
    @PutMapping("/externo/{id}")
    public ResponseEntity<ResponseDTO> alterarUsuarioExterno(@PathVariable Integer id, @RequestBody UsuarioExternoDTO usuarioExterno) {
        try {
            UsuarioEntity usuarioAlterado = usuarioService.alteraUsuarioExterno(id, usuarioExterno);
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .message(CHANGED_SUCCESS)
                    .content(usuarioAlterado)
                    .build();
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error(e.getMessage());
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message(UNEXPECTED_ERROR)
                    .build();
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(response);
        }
    }


    @ApiOperation(
            value = "Consulta usuário por ID",
            notes = "Retorna os dados do usuário correspondente ao identificador informado."
    )
    @GetMapping("/{id}")
    public ResponseEntity<ResponseDTO> getById(@PathVariable Integer id) {
        UsuarioEntity result = usuarioService.findById(id);
        if (result == null) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message(NO_RECORD_FOUND)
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


    @ApiOperation(
            value = "Lista usuários",
            notes = "Retorna uma lista paginada de usuários, permitindo filtro por nome ou outros critérios."
    )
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
                    .message(UNEXPECTED_ERROR)
                    .build();
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(response);
        }
    }

    @ApiOperation(
            value = "Lista usuários da empresa",
            notes = "Retorna os usuários vinculados à empresa informada."
    )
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
                    .message(UNEXPECTED_ERROR)
                    .build();
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(response);
        }
    }

    @ApiOperation(
            value = "Remove usuário",
            notes = "Remove um usuário do sistema utilizando o e-mail informado."
    )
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
                    .message(UNEXPECTED_ERROR)
                    .build();
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(response);
        }
    }

    @ApiOperation(
            value = "Exporta usuários para Excel",
            notes = "Gera um arquivo Excel contendo os usuários cadastrados, podendo filtrar por empresa."
    )
    @GetMapping("/excel")
    public ResponseEntity<ByteArrayResource> export(@RequestParam(value = "empresa", required = false) String empresa) {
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
            return new ResponseEntity<>(null, new HttpHeaders(), HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            log.error("Erro ao exportar usuários", e);
            return new ResponseEntity<>(null, new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @ApiOperation(
            value = "Consulta usuário logado",
            notes = "Retorna os dados do usuário autenticado."
    )
    @GetMapping("/me")
    public ResponseEntity<ResponseDTO> getUsuarioLogado(Authentication authentication) {
        try {
            UsuarioEntity usuario = usuarioService.findByEmail(authentication.getName());
            if (usuario == null) {
                ResponseDTO response = ResponseDTO.builder()
                        .level(ResponseLevel.ERROR)
                        .message(NO_RECORD_FOUND)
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
                    .message(UNEXPECTED_ERROR)
                    .build();
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(response);
        }
    }

    @ApiOperation(
            value = "Atualiza foto do usuário",
            notes = "Realiza o upload da foto do usuário autenticado. Formatos suportados: JPEG, PNG, GIF e WebP."
    )
    @PostMapping(value = "/me/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ResponseDTO> uploadFoto(Authentication authentication, @RequestParam("file") MultipartFile file) {
        try {
            UsuarioEntity usuario = usuarioService.findByEmail(authentication.getName());
            if (usuario == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(ResponseDTO.builder().level(ResponseLevel.ERROR).message(NO_RECORD_FOUND).build());
            }
            UsuarioEntity atualizado = usuarioService.uploadFoto(usuario, file);
            return ResponseEntity.ok(ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .message(CHANGED_SUCCESS)
                    .content(atualizado)
                    .build());
        } catch (br.com.onebyone.auto4doc.exception.UsuarioException e) {
            log.warn(e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(ResponseDTO.builder().level(ResponseLevel.ERROR).message(e.getMessage()).build());
        } catch (IOException e) {
            log.error(e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ResponseDTO.builder().level(ResponseLevel.ERROR).message(UNEXPECTED_ERROR).build());
        }
    }

    @ApiOperation(
            value = "Consulta foto do usuário",
            notes = "Retorna a foto de perfil do usuário autenticado."
    )
    @GetMapping(value = "/me/foto", produces = { MediaType.IMAGE_JPEG_VALUE, MediaType.IMAGE_PNG_VALUE, MediaType.IMAGE_GIF_VALUE, "image/webp" })
    public ResponseEntity<byte[]> getFoto(Authentication authentication) {
        try {
            UsuarioEntity usuario = usuarioService.findByEmail(authentication.getName());
            if (usuario == null) {
                return ResponseEntity.notFound().build();
            }
            byte[] bytes = usuarioService.getFotoBytes(usuario);
            if (bytes == null || bytes.length == 0) {
                return ResponseEntity.notFound().build();
            }
            String fotoUrl = usuario.getFotoUrl();
            String contentType = MediaType.IMAGE_JPEG_VALUE;
            if (fotoUrl != null) {
                if (fotoUrl.endsWith(".png")) contentType = MediaType.IMAGE_PNG_VALUE;
                else if (fotoUrl.endsWith(".gif")) contentType = MediaType.IMAGE_GIF_VALUE;
                else if (fotoUrl.endsWith(".webp")) contentType = "image/webp";
            }
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .body(bytes);
        } catch (Exception e) {
            log.error(e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @ApiOperation(
            value = "Solicita redefinição de senha",
            notes = "Envia as instruções para redefinição de senha ao e-mail informado."
    )
    @PostMapping("/esqueceu-senha")
    public ResponseEntity<ResponseDTO> resetPassword(@RequestBody UsuarioAlteraSenhaDTO usuario) {
        try {
            usuarioService.resetPassword(usuario.getEmail());
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .message(REQUEST_SENT_SUCCESSFULLY)
                    .build();
            return ResponseEntity.ok(response);
        } catch (UsuarioException e) {
            log.warn(e.getMessage());
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .message(REQUEST_SENT_SUCCESSFULLY)
                    .build();
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error(e.getMessage());
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message(UNEXPECTED_ERROR)
                    .build();
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(response);
        }
    }

    @ApiOperation(
            value = "Altera senha",
            notes = "Altera a senha do usuário autenticado mediante validação da senha atual."
    )
    @PutMapping("/altera-senha")
    public ResponseEntity<ResponseDTO> changePassword(Authentication authentication, @RequestBody UsuarioAlteraSenhaDTO alteraSenha) {
        try {
            UsuarioEntity usuario = usuarioService.findByEmail(authentication.getName());
            if (usuario == null) return null;

            UsuarioEntity usuarioAlterado = usuarioService.changePassword(usuario, alteraSenha.getSenha(), alteraSenha.getNovaSenha());
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .message(CHANGED_SUCCESS)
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
                    .message(UNEXPECTED_ERROR)
                    .build();
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(response);
        }
    }

    @ApiOperation(
            value = "Pesquisa usuários",
            notes = "Realiza uma pesquisa paginada de usuários utilizando os filtros informados."
    )
    @GetMapping("/search")
    public ResponseEntity<ResponseDTO> search(UsuarioPorEmpresaFilter usuarioPorEmpresaFilter, Pageable pageable) {
        try {
            Page<UsuarioPorEmpresaEntity> usuarios = usuarioService.search(usuarioPorEmpresaFilter, pageable);
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .content(usuarios)
                    .build();
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error(e.getMessage());
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message(UNEXPECTED_ERROR)
                    .build();
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(response);
        }
    }

}
