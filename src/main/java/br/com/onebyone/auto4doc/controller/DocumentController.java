package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.service.NFSeService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController()
@CrossOrigin(origins = "*")
@RequestMapping("document")
public class DocumentController {

    private final NFSeService nfSeService;
    private final ObjectMapper objectMapper;

    public DocumentController(NFSeService nfSeService, ObjectMapper objectMapper) {
        this.nfSeService = nfSeService;
        this.objectMapper = objectMapper;
    }

    @PostMapping("/{id}")
    public ResponseEntity<Void> handleDocument(@RequestBody Object object, @PathVariable String id) {
        log.info(object.toString());
        try {
//            nfSeService.createNFSeByUpload(objectMapper.valueToTree(object), id);
        } catch(Exception e) {
            log.error("Erro parseando arquivo da nota fiscal: " + e.getMessage());
        }
        return ResponseEntity.noContent().build();
    }
}
