package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.UsuarioEntity;
import br.com.onebyone.auto4doc.service.UsuarioService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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

    @ApiOperation(value = "Buscar pelo id do usuario")
    @GetMapping("/{id}")
    public ResponseEntity<UsuarioEntity> getById(@PathVariable Long id){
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

    @ApiOperation(value = "Apagar usuario do sistema")
    @DeleteMapping()
    public ResponseEntity<Void> apagaUsuario(@RequestParam(value = "email") String email){
        try {
            usuarioService.apagaUsuario(email);
            return ResponseEntity.ok().build();
        } catch (Exception e){
            return ResponseEntity.internalServerError().build();
        }
    }
}
