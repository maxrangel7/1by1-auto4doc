package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.UsuarioEntity;
import br.com.onebyone.auto4doc.db.model.UsuarioAlteraSenhaDTO;
import br.com.onebyone.auto4doc.db.model.UsuarioDTO;
import br.com.onebyone.auto4doc.exception.UsuarioException;
import br.com.onebyone.auto4doc.service.UsuarioService;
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
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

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
    public ResponseEntity<UsuarioEntity> criarUsuario(@RequestBody UsuarioEntity usuario){
        try {
            UsuarioEntity usuarioPersistido = usuarioService.criaUsuario(usuario);
            return ResponseEntity.ok(usuarioPersistido);
        } catch (Exception e){
            return ResponseEntity.internalServerError().build();
        }
    }

    @ApiOperation(value = "Cadastrar novo usuario no sistema")
    @PostMapping("/externo")
    public ResponseEntity<?> criarUsuarioExterno(@RequestBody UsuarioEntity usuario){
        try {
            UsuarioEntity usuarioExterno = usuarioService.criaUsuarioExterno(usuario);
            return ResponseEntity.ok(usuarioExterno);
        } catch (Exception e){
            // return ResponseEntity.internalServerError().build();
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(e.toString());
        }
    }

    @ApiOperation(value = "Alterar usuario no sistema")
    @PutMapping("/{id}")
    public ResponseEntity<?> alterarUsuario(@PathVariable Integer id, @RequestBody UsuarioEntity usuario){
        try {
            UsuarioEntity usuarioAlterado = usuarioService.alteraUsuario(id, usuario);
            return ResponseEntity.ok(usuarioAlterado);
        } catch (Exception e){
            return  ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(e.toString());
        }
    }


    @ApiOperation(value = "Buscar pelo id do usuario")
    @GetMapping("/{id}")
    public ResponseEntity<UsuarioEntity> getById(@PathVariable Integer id){
        UsuarioEntity result = usuarioService.findById(id);
        return new ResponseEntity<>(result, result != null ? HttpStatus.OK : HttpStatus.NO_CONTENT);
    }


    @ApiOperation(value = "Listar usuarios do sistemas")
    @GetMapping()
    public ResponseEntity<Page<UsuarioEntity>> listaUsuarios(@RequestParam(value = "filter", required = false) String filter, Pageable pageable){
        try {
            Page<UsuarioEntity> usuarios = usuarioService.listaUsuarios(filter, pageable);
            return ResponseEntity.ok(usuarios);
        } catch (Exception e){
            return ResponseEntity.internalServerError().build();
        }
    }

    @ApiOperation(value = "Listar usuarios da empresa")
    @GetMapping("/empresas/{codigo}")
    public ResponseEntity<Page<UsuarioEntity>> listaUsuariosEmpresa(@PathVariable String codigo, Pageable pageable){
        try {
            Page<UsuarioEntity> usuarios = usuarioService.listaUsuariosEmpresa(codigo, pageable);
            return ResponseEntity.ok(usuarios);
        } catch (Exception e){
            return ResponseEntity.internalServerError().build();
        }
    }

    @ApiOperation(value = "Apagar usuario do sistema")
    @DeleteMapping()
    //    @RolesAllowed("ADMIN")
    public ResponseEntity<Void> apagaUsuario(@RequestParam(value = "email") String email){
        try {
            usuarioService.apagaUsuario(email);
            return ResponseEntity.ok().build();
        } catch (Exception e){
            return ResponseEntity.internalServerError().build();
        }
    }

    @ApiOperation(value = "Retornar lista de usuários em formato xlsx")
    @GetMapping("/excel")
    public ResponseEntity<ByteArrayResource> export(@RequestParam(value = "empresa", required = false) String empresa){
        try {
            File file = usuarioService.exportByEmpresa(empresa);

            if (file != null) {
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
            }
            // No data
            return ResponseEntity.notFound().build();
        } catch (IOException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @ApiOperation(value = "Obter usuário logado no sistema")
    @GetMapping("/me")
    public ResponseEntity<UsuarioEntity> getUsuarioLogado(Authentication authentication){
        try {
            UsuarioEntity usuario = usuarioService.findByEmail(authentication.getName());
            if(usuario == null) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(usuario);
        } catch (Exception e){
            return ResponseEntity.internalServerError().build();
        }
    }

    @ApiOperation(value = "Redefinir senha do usuário")
    @PostMapping("/esqueceu-senha")
    public ResponseEntity<Void> resetPassword(@RequestBody UsuarioDTO usuario){
        try {
            usuarioService.resetPassword(usuario.getEmail());
            return ResponseEntity.ok().build();
        } catch (Exception e){
            return ResponseEntity.internalServerError().build();
        }
    }

    @ApiOperation(value = "Alterar senha do usuário")
    @PutMapping("/altera-senha")
    public ResponseEntity<?> changePassword(Authentication authentication, @RequestBody UsuarioAlteraSenhaDTO alteraSenha){
        try {
            UsuarioEntity usuario = usuarioService.findByEmail(authentication.getName());
            if(usuario == null) {
                return ResponseEntity.notFound().build();
            }
            UsuarioEntity usuarioAlterado = usuarioService.changePassword(usuario, alteraSenha.getSenhaAtual(), alteraSenha.getNovaSenha());
            return ResponseEntity.ok(usuarioAlterado);
        } catch (UsuarioException e){
            return ResponseEntity.badRequest().build();
        } catch (Exception e){
            return ResponseEntity.internalServerError().build();
        }
    }

}
