package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.EstabelecimentoPorUsuarioEntity;
import br.com.onebyone.auto4doc.service.EstabelecimentoService;
import io.swagger.annotations.Api;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Api(value = "Estabelecimentos")
@RestController
@CrossOrigin(origins = "*")
public class EstabelecimentoController {
    private final EstabelecimentoService service;

    public EstabelecimentoController(EstabelecimentoService service) {
        this.service = service;
    }

    @GetMapping("/estabelecimentos")
    public ResponseEntity<Page<EstabelecimentoEntity>> getAll(Pageable page) {
        return new ResponseEntity<>(service.getAll(page), HttpStatus.OK);
    }

    @GetMapping("/estabelecimentos/{codigo}")
    public ResponseEntity<EstabelecimentoEntity> getByCodigo(@PathVariable String codigo) {
        EstabelecimentoEntity result = service.findById(codigo);
        return new ResponseEntity<>(result, result != null ? HttpStatus.OK : HttpStatus.NO_CONTENT);
    }

    @PutMapping("/estabelecimentos/{codigo}")
    public ResponseEntity<EstabelecimentoEntity> update(@PathVariable("codigo") String codigo,
                                 @RequestBody EstabelecimentoPorUsuarioEntity estabelecimento) {
        EstabelecimentoEntity updated = service.update(codigo, estabelecimento);
        return updated != null? ResponseEntity.ok().body(updated) : ResponseEntity.notFound().build();
    }

    @GetMapping("/empresas/{codigo}/estabelecimentos")
    public ResponseEntity<Page<EstabelecimentoEntity>> getEstabelecimentos(@PathVariable String codigo,Pageable page) {
        Page<EstabelecimentoEntity> result = service.getEstabelecimentos(codigo, page);
        return new ResponseEntity<>(result, (result == null || result.isEmpty()) ? HttpStatus.NO_CONTENT : HttpStatus.OK);
    }

    @GetMapping("/empresas/{codigo}/estabelecimentos/usuarios/{usuario}")
    public ResponseEntity<Page<EstabelecimentoPorUsuarioEntity>> getEstabelecimentosPorUsuario(@PathVariable String codigo, @PathVariable String usuario, Pageable page) {
        Page<EstabelecimentoPorUsuarioEntity> result = service.getEstabelecimentosPorUsuario(Integer.valueOf(usuario), codigo, page);
        return new ResponseEntity<>(result, (result == null || result.isEmpty()) ? HttpStatus.NO_CONTENT : HttpStatus.OK);
    }
}
