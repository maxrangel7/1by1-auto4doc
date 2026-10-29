package br.com.onebyone.rec4doc.controller;

import br.com.onebyone.rec4doc.db.entity.NFeEntity;
import br.com.onebyone.rec4doc.db.model.ResponseDTO;
import br.com.onebyone.rec4doc.db.model.ResponseLevel;
import br.com.onebyone.rec4doc.db.repository.NFeFilter;
import br.com.onebyone.rec4doc.model.ManifestacaoRequest;
import br.com.onebyone.rec4doc.model.NFeDTO;
import br.com.onebyone.rec4doc.service.NFeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

@Slf4j
@RestController
@CrossOrigin(origins = "*")
@RequestMapping(value = "/nfes")
public class NFeController {

    private static final String RECORD_NOT_FOUND = "Nenhum registro encontrado.";

    private final NFeService nfeService;

    public NFeController(NFeService nfeService) {
        this.nfeService = nfeService;
    }

    @GetMapping()
    public ResponseEntity<ResponseDTO> search(NFeFilter nfeFilter, Pageable pageable) {
        Optional<Page<NFeDTO>> page = Optional.ofNullable(nfeService.search(nfeFilter, pageable));
        if (page.isEmpty() || page.get().isEmpty()) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message(RECORD_NOT_FOUND)
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.INFO)
                .content(page.get())
                .build();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ResponseDTO> getById(@PathVariable String id) {
        NFeEntity nfe = nfeService.findById(id);
        if (nfe == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                    ResponseDTO.builder().level(ResponseLevel.ERROR).message(RECORD_NOT_FOUND).build());
        }
        return ResponseEntity.ok(ResponseDTO.builder().level(ResponseLevel.INFO).content(nfe).build());
    }

    @GetMapping("/xml/{id}")
    public ResponseEntity<ByteArrayResource> viewXml(@PathVariable String id) {
        String xml = nfeService.getXml(id);
        if (xml == null) {
            return new ResponseEntity<>(null, new HttpHeaders(), HttpStatus.NOT_FOUND);
        }
        ByteArrayResource resource = new ByteArrayResource(xml.getBytes(StandardCharsets.UTF_8));
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.add("Content-Type", "application/xml; charset=utf-8");
        httpHeaders.add(HttpHeaders.CONTENT_DISPOSITION, String.format("inline;filename=\"nfe-%s.xml\"", id));
        httpHeaders.setCacheControl("must-revalidate, post-check=0, pre-check=0");
        return ResponseEntity.ok().headers(httpHeaders).body(resource);
    }

    @PostMapping("/manifestacao")
    public ResponseEntity<ResponseDTO> manifestacao(@RequestBody ManifestacaoRequest req) {
        try {
            String resultado = nfeService.manifestar(req);
            return ResponseEntity.ok(ResponseDTO.builder()
                    .level(ResponseLevel.INFO).message(resultado).build());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                    ResponseDTO.builder().level(ResponseLevel.ERROR).message(e.getMessage()).build());
        }
    }
}
