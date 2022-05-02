package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.NotaFiscalEntity;
import br.com.onebyone.auto4doc.service.NotaService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Api(value = "API REST Auto4Doc")
@CrossOrigin(origins = "*")
@RestController
@RequestMapping(value = "/api")
public class NotasController {

    @Autowired
    private NotaService service;

    @ApiOperation(value = "Retorna lista de notas de cada tomador")
    @GetMapping("/notas/{cnpjTomador}")
    ResponseEntity<List> notas(@PathVariable String cnpjTomador){
        List<NotaFiscalEntity> lista = service.buscaPorTomador(cnpjTomador);
        return ResponseEntity.ok(lista);
    }

}
