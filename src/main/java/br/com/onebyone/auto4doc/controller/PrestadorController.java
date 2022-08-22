package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.service.PrestadorService;
import io.swagger.annotations.Api;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Api(value = "Prestadores")
@RestController
@CrossOrigin(origins = "*")
public class PrestadorController {
    private final PrestadorService service;

    public PrestadorController(PrestadorService service) {
        this.service = service;
    }

    @GetMapping("/prestadores")
    public ResponseEntity<Page<PrestadorEntity>> getAll(Pageable page) {
        return new ResponseEntity<>(service.getAll(page), HttpStatus.OK);
    }

    @GetMapping("/prestadores/{codigo}")
    public ResponseEntity<PrestadorEntity> getByCodigo(@PathVariable String codigo) {
        PrestadorEntity result = service.getById(codigo);
        return new ResponseEntity<>(result, result != null ? HttpStatus.OK : HttpStatus.NO_CONTENT);
    }

    @PutMapping("/prestadores/{codigo}")
    public ResponseEntity<PrestadorEntity> update(@PathVariable("codigo") String codigo,
                                                        @RequestBody PrestadorEntity prestador) {
        PrestadorEntity updated = service.update(codigo, prestador);
        return updated != null? ResponseEntity.ok().body(updated) : ResponseEntity.notFound().build();
    }
}
