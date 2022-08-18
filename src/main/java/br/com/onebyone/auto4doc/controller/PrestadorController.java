package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.service.PrestadorService;
import io.swagger.annotations.Api;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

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
}
