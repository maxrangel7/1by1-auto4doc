package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.NotaFiscalEntity;

import br.com.onebyone.auto4doc.db.repository.NotaFiscalFilter;
import br.com.onebyone.auto4doc.db.repository.NotasRepository;

import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;

import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Api(value = "API REST Auto4Doc")
@CrossOrigin(origins = "*")
@RestController
@RequestMapping(value = "/api")
public class NotasController {

    @Autowired
    private NotasRepository notasRepository;

    @GetMapping
    public ResponseEntity<Page> pesquisar(NotaFiscalFilter notaFiscalFilter, Pageable pageable){
        Optional<Page> lancamento = Optional.ofNullable(notasRepository.tomador(notaFiscalFilter, pageable));
        return lancamento.isPresent() ? ResponseEntity.ok(lancamento.get()) : ResponseEntity.notFound().build();
    }

    @ApiOperation(value = "Retorna lista de notas de cada tomador")
    @GetMapping("/tomadores/{tomador}")
    public ResponseEntity<List> filtarPorTomador(@PathVariable String tomador) {
        Optional<List> lancamento = Optional.ofNullable(notasRepository.findByTomador(tomador));
        return lancamento.isPresent() ? ResponseEntity.ok(lancamento.get()) : ResponseEntity.notFound().build();
    }

    @ApiOperation(value = "Retorna lista de notas com todos os filtros")
    @GetMapping("/filtros")
    public ResponseEntity<List> filtarPorTodosFiltros(@RequestParam String tomador, @RequestParam String prestador, @RequestParam Long numNfInicio, @RequestParam Long numNfFim,
                                                      @RequestParam @DateTimeFormat(pattern="yyyy-MM-dd") LocalDate dhInicio,
                                                      @RequestParam @DateTimeFormat(pattern="yyyy-MM-dd") LocalDate dhFim) {
        Optional<List> lancamento = Optional.ofNullable(notasRepository.findByTomadorNumNfData(tomador, prestador, numNfInicio, numNfFim, dhInicio, dhFim));
        return lancamento.isPresent() ? ResponseEntity.ok(lancamento.get()) : ResponseEntity.notFound().build();
    }




}
