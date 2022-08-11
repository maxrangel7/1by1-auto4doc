package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.EmpresaEntity;
import br.com.onebyone.auto4doc.db.entity.EmpresaPorUsuarioEntity;
import br.com.onebyone.auto4doc.service.EmpresaService;
import io.swagger.annotations.Api;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Api(value = "Empresas")
@CrossOrigin(origins = "*")
@RestController
public class EmpresaController {
    private final EmpresaService empresaService;

    public EmpresaController(EmpresaService empresaService) {
        this.empresaService = empresaService;
    }

    @GetMapping("/empresas")
    public ResponseEntity<List<EmpresaEntity>> getAll() {
        return new ResponseEntity<>(empresaService.getAll(), HttpStatus.OK);
    }

    @GetMapping("/empresas/{codigo}")
    public ResponseEntity<EmpresaEntity> getByCodigo(@PathVariable String codigo) {
        EmpresaEntity result = empresaService.getById(codigo);
        return new ResponseEntity<>(result, result != null ? HttpStatus.OK : HttpStatus.NO_CONTENT);
    }

    @GetMapping("/empresas/usuario/{usuario}")
    public ResponseEntity<List<EmpresaPorUsuarioEntity>> getEmpresasPorUsuario(@PathVariable String usuario) {
        List<EmpresaPorUsuarioEntity> result = empresaService.getEmpresasPorUsuario(Integer.valueOf(usuario));
        return new ResponseEntity<>(result, (result == null || result.isEmpty()) ? HttpStatus.NO_CONTENT : HttpStatus.OK);
    }
}
