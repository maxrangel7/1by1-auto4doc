package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.EmpresaEntity;
import br.com.onebyone.auto4doc.db.entity.EmpresaPorUsuarioEntity;
import br.com.onebyone.auto4doc.service.EmpresaService;
import io.swagger.annotations.Api;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Api(value = "Empresas")
@RestController
@CrossOrigin(origins = "*")
public class EmpresaController {
    private final EmpresaService empresaService;

    public EmpresaController(EmpresaService empresaService) {
        this.empresaService = empresaService;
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

    @GetMapping("/empresas/usuario/{usuario}")
    public ResponseEntity<Page<EmpresaPorUsuarioEntity>> getEmpresasPorUsuario(@PathVariable String usuario, Pageable page) {
        Page<EmpresaPorUsuarioEntity> result = empresaService.getEmpresasPorUsuario(Integer.valueOf(usuario), page);
        return new ResponseEntity<>(result, (result == null || result.isEmpty()) ? HttpStatus.NO_CONTENT : HttpStatus.OK);
    }
}
