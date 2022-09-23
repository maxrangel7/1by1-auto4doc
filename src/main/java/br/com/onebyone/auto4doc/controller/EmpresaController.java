package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.EmpresaEntity;
import br.com.onebyone.auto4doc.db.entity.EmpresaPorUsuarioEntity;
import br.com.onebyone.auto4doc.db.entity.UsuarioEntity;
import br.com.onebyone.auto4doc.service.EmpresaService;
import br.com.onebyone.auto4doc.service.UsuarioService;
import io.swagger.annotations.Api;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@Api(value = "Empresas")
@RestController
@CrossOrigin(origins = "*")
public class EmpresaController {
    private final EmpresaService empresaService;
    private final UsuarioService usuarioService;

    public EmpresaController(EmpresaService empresaService, UsuarioService usuarioService) {
        this.empresaService = empresaService;
        this.usuarioService = usuarioService;
    }

    @GetMapping("/empresas")
    public ResponseEntity<Page<EmpresaEntity>> getAll(Pageable page) {
        return new ResponseEntity<>(empresaService.getAll(page), HttpStatus.OK);
    }

    @GetMapping("/empresas/{codigo}")
    public ResponseEntity<EmpresaEntity> getByCodigo(@PathVariable String codigo) {
        EmpresaEntity result = empresaService.getById(codigo);
        return new ResponseEntity<>(result, result != null ? HttpStatus.OK : HttpStatus.NO_CONTENT);
    }

    @GetMapping("/empresas/{codigo}/usuarios")
    public ResponseEntity<UsuarioEntity> getUsuarios(@PathVariable String codigo) {
        //EmpresaEntity result = empresaService.getById(codigo);
        return null;
    }

    @GetMapping("/empresas/usuarios")
    public ResponseEntity<Page<EmpresaPorUsuarioEntity>> getEmpresasUsuarioLogado(Authentication authentication, Pageable page) {
        UsuarioEntity usuario = usuarioService.findByEmail(authentication.getName());
        if(usuario == null) {
            return ResponseEntity.notFound().build();
        }
        Page<EmpresaPorUsuarioEntity> result = empresaService.getEmpresasPorUsuario(usuario.getId(), page);
        return new ResponseEntity<>(result, (result == null || result.isEmpty()) ? HttpStatus.NO_CONTENT : HttpStatus.OK);
    }

    @GetMapping("/empresas/usuarios/{usuario}")
    public ResponseEntity<Page<EmpresaPorUsuarioEntity>> getEmpresasUsuario(@PathVariable String usuario, Pageable page) {
        Page<EmpresaPorUsuarioEntity> result = empresaService.getEmpresasPorUsuario(Integer.valueOf(usuario), page);
        return new ResponseEntity<>(result, (result == null || result.isEmpty()) ? HttpStatus.NO_CONTENT : HttpStatus.OK);
    }
}
