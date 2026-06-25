package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.db.entity.MensagemEntity;
import br.com.onebyone.auto4doc.db.model.ResponseDTO;
import br.com.onebyone.auto4doc.db.model.ResponseLevel;
import br.com.onebyone.auto4doc.service.MensagemService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Api(value = "Mensagens")
@RestController
@RequestMapping(value = "/mensagens")
public class MensagemController {
    private final MensagemService mensagemService;

    public MensagemController(MensagemService mensagemService) {
        this.mensagemService = mensagemService;
    }

    @ApiOperation(
            value = "Lista mensagens",
            notes = "Retorna todas as mensagens cadastradas na aplicação."
    )
    @GetMapping
    public ResponseEntity<ResponseDTO> list() {
        List<MensagemEntity> mensagens = mensagemService.findAll();
        ResponseDTO response = ResponseDTO.builder()
                .level(ResponseLevel.INFO)
                .content(mensagens)
                .build();
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
