package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.NotaDebitoEntity;
import br.com.onebyone.auto4doc.db.model.ResponseDTO;
import br.com.onebyone.auto4doc.db.model.ResponseLevel;
import br.com.onebyone.auto4doc.model.NotaDebitoDTO;
import br.com.onebyone.auto4doc.service.NotaDebitoService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@Slf4j
@Api(value = "Notas debito")
@RestController
@CrossOrigin(origins = "*")
@RequestMapping(value = "/nds")
public class NotaDebitoController {
    private static final String UNEXPECTED_ERROR = "Erro não esperado.";
    private static final String RECORD_NOT_FOUND = "Nenhum registro encontrado.";
    private static final String CREATED_SUCCESS = "Registro criado com sucesso.";
    private final NotaDebitoService notaDebitoService;

    public NotaDebitoController(NotaDebitoService notaDebitoService) {
        this.notaDebitoService = notaDebitoService;
    }

    @GetMapping()
    public ResponseEntity<ResponseDTO> findByEstabelecimento(String estabelecimento, Pageable pageable) {
        Optional<Page<NotaDebitoEntity>> notaDebitoEntities =
                Optional.ofNullable(notaDebitoService.findByEstabelecimento(estabelecimento, pageable));
        if(notaDebitoEntities.isEmpty()) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message(RECORD_NOT_FOUND)
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.INFO)
                .content(notaDebitoEntities.get())
                .build();
        return ResponseEntity.ok(response);
    }

    @ApiOperation(value = "Cadastrar nova nota de debito no sistema")
    @PostMapping()
    public ResponseEntity<ResponseDTO> createNotaDebito(@RequestBody NotaDebitoDTO notaDebitoDTO) {
        try {
            NotaDebitoEntity notaDebitoEntity = notaDebitoService.createNotaDebito(notaDebitoDTO);
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .message(CREATED_SUCCESS)
                    .content(notaDebitoEntity)
                    .build();
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error(e.getMessage());
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message(UNEXPECTED_ERROR)
                    .build();
            return ResponseEntity.internalServerError().body(response);
        }
    }
}
