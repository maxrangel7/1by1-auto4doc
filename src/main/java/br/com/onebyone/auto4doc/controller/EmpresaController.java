package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.EmpresaEntity;
import br.com.onebyone.auto4doc.db.entity.EmpresaPorUsuarioEntity;
import br.com.onebyone.auto4doc.db.entity.UsuarioEntity;
import br.com.onebyone.auto4doc.db.model.ResponseDTO;
import br.com.onebyone.auto4doc.db.model.ResponseLevel;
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
    private static final String NO_RECORD_FOUND = "Nenhum registro encontrado.";

    private final EmpresaService empresaService;
    private final UsuarioService usuarioService;

    public EmpresaController(EmpresaService empresaService, UsuarioService usuarioService) {
        this.empresaService = empresaService;
        this.usuarioService = usuarioService;
    }

    @GetMapping("/empresas")
    public ResponseEntity<ResponseDTO> getAll(Pageable page) {
        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.INFO)
                .content(empresaService.getAll(page))
                .build();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/empresas/{codigo}")
    public ResponseEntity<ResponseDTO> getByCodigo(@PathVariable String codigo) {
        EmpresaEntity result = empresaService.getById(codigo);
        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.INFO)
                .content(result)
                .build();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/empresas/{codigo}/usuarios")
    public ResponseEntity<ResponseDTO> getUsuarios(@PathVariable String codigo) {
        EmpresaEntity empresaEntity = empresaService.getById(codigo);
        if (empresaEntity == null) {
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
                .content(empresaEntity.getUsuario())
                .build();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/empresas/usuarios")
    public ResponseEntity<ResponseDTO> getEmpresasUsuarioLogado(Authentication authentication, Pageable page) {
        UsuarioEntity usuario = usuarioService.findByEmail(authentication.getName());
        if(usuario == null) {
            return ResponseEntity.notFound().build();
        }
        Page<EmpresaPorUsuarioEntity> result = empresaService.getEmpresasPorUsuario(usuario.getId(), page);
        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.INFO)
                .content(result)
                .build();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/empresas/usuarios/{usuario}")
    public ResponseEntity<ResponseDTO> getEmpresasUsuario(@PathVariable String usuario, Pageable page) {
        Page<EmpresaPorUsuarioEntity> result = empresaService.getEmpresasPorUsuario(Integer.valueOf(usuario), page);
        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.INFO)
                .content(result)
                .build();
        return ResponseEntity.ok(response);
    }
}
