package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.Usuario;
import br.com.onebyone.auto4doc.service.UsuarioService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Api(value = "Usuários")
@CrossOrigin(origins = "*")
@RestController
@RequestMapping(value = "/usuario")
public class UsuarioController {

    private final UsuarioService usuarioService;

    UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @ApiOperation(value = "Cadastrar novo usuário no sistema")
    @PostMapping()
    public ResponseEntity<Usuario> criarUsuario(@RequestBody Usuario usuario){
        try {
            Usuario usuarioPersistido = usuarioService.criaUsuario(usuario);
            return ResponseEntity.ok(usuarioPersistido);
        } catch (Exception e){
            return ResponseEntity.internalServerError().build();
        }
    }
}
