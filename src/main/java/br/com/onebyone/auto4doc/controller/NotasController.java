package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.NotaFiscalEntity;
import br.com.onebyone.auto4doc.db.repository.NotaFiscalFilter;
import br.com.onebyone.auto4doc.db.repository.NotasRepository;
import br.com.onebyone.auto4doc.db.repository.SearchCriteria;
import br.com.onebyone.auto4doc.service.NotaService;
import br.com.onebyone.auto4doc.util.NumeroRecibo;

import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Api(value = "API REST Auto4Doc")
@CrossOrigin(origins = "*")
@RestController
@RequestMapping(value = "/api")
public class NotasController {

    @Autowired
    private NotaService notaService;

    @Autowired
    private NotasRepository notasRepository;

    @ApiOperation(value = "Consultar notas")
    @GetMapping("/notas")
    public Page<NotaFiscalEntity> search(@RequestParam(value = "searchNota", required = false) String searchNota,
                                         @RequestParam(value = "page", required = false, defaultValue = "0") Integer page,				  // zero-based page index
                                         @RequestParam(value = "size", required = false, defaultValue = "10") Integer size,				  // the size of the page to be returned
                                         @RequestParam(value = "direction", required = false, defaultValue = "asc") String direction,	  // direction must not be {@literal null}
                                         @RequestParam(value = "orderBy", required = false, defaultValue = "dhEmissao") String orderBy){  // properties must not be {@literal null}

        List<SearchCriteria> paramsFiltro = this.setSearchCriteria(searchNota);

        return notaService.findAll(paramsFiltro, PageRequest.of(page, size, Sort.Direction.fromString(direction), orderBy));
    }

    @ApiOperation(value = "Consultar notas de um tomador especifico")
    @GetMapping("/notas/{tomador}")
    public ResponseEntity<List> filtarPorTomador(@PathVariable String tomador) {
        Optional<List> lancamento = Optional.ofNullable(notasRepository.findByTomador(tomador));
        return lancamento.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @ApiOperation(value = "Consultar notas utilizando todos os filtros")
    @GetMapping("/notas/all")
    public ResponseEntity<List> filtarPorTodosFiltros(@RequestParam String tomador, @RequestParam String prestador, @RequestParam Long numNfInicio, @RequestParam Long numNfFim,
                                                      @RequestParam @DateTimeFormat(pattern="yyyy-MM-dd") LocalDate dhInicio,
                                                      @RequestParam @DateTimeFormat(pattern="yyyy-MM-dd") LocalDate dhFim) {
        Optional<List> lancamento = Optional.ofNullable(notasRepository.findByTomadorNumNfData(tomador, prestador, numNfInicio, numNfFim, dhInicio, dhFim));
        return lancamento.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @ApiOperation(value = "Enviar notas para arquivo S3")
    @PostMapping("notas/pdfs")
    public ResponseEntity<String> upload(@RequestParam("files") MultipartFile[] pdfNota) throws IOException {
        String numeroRecibo = new NumeroRecibo().next();
        boolean b = notaService.salvaPdfnoS3(pdfNota, numeroRecibo);
        return  b? ResponseEntity.ok("PDF(s) Gravado(s) com sucesso! Recibo de entrega: "+numeroRecibo) : ResponseEntity.notFound().build();
    }

    @ApiOperation(value = "Cadastra uma nota")
    @PutMapping("notas/")
    public String incluir(NotaFiscalEntity notaFiscalEntity){
        return null;
    }

    @ApiOperation(value = "Retorna arquivos pdfs da lista de notas")
    @GetMapping("notas/pdfs")
    public String download(NotaFiscalFilter notaFiscalFilter){
        return null;
    }

    @ApiOperation(value = "Retorna notas da lista em formato xls")
    @GetMapping("notas/excel")
    public ResponseEntity <ByteArrayResource>exportar(@RequestParam(value = "searchNota", required = false) String searchNota){
        List<SearchCriteria> paramsFiltro = this.setSearchCriteria(searchNota);
        File file = notaService.exportarAll(paramsFiltro);
        try {
            Path path = Paths.get(file.getAbsolutePath());
            ByteArrayResource resource = new ByteArrayResource(Files.readAllBytes(path));
            return ResponseEntity.ok()
                    .contentType(MediaType.valueOf("application/vnd.ms-excel"))
                    .header(HttpHeaders.CONTENT_DISPOSITION,"attachment:filename=\""+file.getName()+"\"")
                    .body(resource);
        } catch (IOException e) {
            e.printStackTrace();
            return ResponseEntity.notFound().build();
        }

    }

    private List<SearchCriteria> setSearchCriteria(String search) {
        List<SearchCriteria> params = new ArrayList<SearchCriteria>();
        if (search != null) {
            Pattern pattern = Pattern.compile("(\\w+?)(:|!:|<|<=|>|>=)(\\w+?),");
            Matcher matcher = pattern.matcher(search + ",");
            while (matcher.find()) {
                params.add(new SearchCriteria(matcher.group(1),
                        matcher.group(2), matcher.group(3)));
            }
        }
        return params;
    }

}
