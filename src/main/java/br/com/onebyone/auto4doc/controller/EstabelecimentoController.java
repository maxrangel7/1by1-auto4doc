package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.EstabelecimentoPorUsuarioEntity;
import br.com.onebyone.auto4doc.service.EstabelecimentoService;
import io.swagger.annotations.Api;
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
public class EstabelecimentoController {
    private final EstabelecimentoService service;

    public EstabelecimentoController(EstabelecimentoService service) {
        this.service = service;
    }

    @GetMapping("/estabelecimentos")
    public ResponseEntity<List<EstabelecimentoEntity>> getAll() {
        return new ResponseEntity<>(service.getAll(), HttpStatus.OK);
    }

    @GetMapping("/estabelecimentos/{codigo}")
    public ResponseEntity<EstabelecimentoEntity> getByCodigo(@PathVariable String codigo) {
        EstabelecimentoEntity result = service.findById(codigo);
        return new ResponseEntity<>(result, result != null ? HttpStatus.OK : HttpStatus.NO_CONTENT);
    }


    @GetMapping("/empresas/{codigo}/estabelecimentos")
    public ResponseEntity<List<EstabelecimentoEntity>> getEstabelecimentos(@PathVariable String codigo) {
        List<EstabelecimentoEntity> result = service.getEstabelecimentos(codigo);
        return new ResponseEntity<>(result, (result == null || result.isEmpty()) ? HttpStatus.NO_CONTENT : HttpStatus.OK);
    }

    @GetMapping("/empresas/estabelecimentos/usuario/{usuario}")
    public ResponseEntity<List<EstabelecimentoPorUsuarioEntity>> getEstabelecimentosPorUsuario(@PathVariable String usuario) {
        List<EstabelecimentoPorUsuarioEntity> result = service.getEstabelecimentosPorUsuario(Integer.valueOf(usuario));
        return new ResponseEntity<>(result, (result == null || result.isEmpty()) ? HttpStatus.NO_CONTENT : HttpStatus.OK);
    }
}
