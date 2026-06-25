package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.service.DfeProxyService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Required;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@Api(value = "DFE (proxy)")
@RestController
@RequestMapping("/external-api")
public class DfeProxyController {

    private final DfeProxyService dfeProxyService;

    public  DfeProxyController(DfeProxyService dfeProxyService) {
        this.dfeProxyService = dfeProxyService;
    }

    @ApiOperation(
            value = "Consulta eventos DPS via proxy DFE",
            notes = "Realiza o encaminhamento da consulta ao serviço DFE e retorna os eventos DPS encontrados para a chave de acesso informada."
    )
    @GetMapping("/consultarEventosDPS")
    public ResponseEntity<String> consultarEventosDPS(
            @RequestParam(name = "chaveAcesso", defaultValue = "") String chaveAcesso,
            @RequestParam(name = "empresaId", required = false) String empresaId) {
        log.info("Realizando proxy para DFE");
        ResponseEntity<String> upstream = dfeProxyService.consultarEventosDPS(chaveAcesso, empresaId);
        return new ResponseEntity<>(upstream.getBody(), upstream.getHeaders(), upstream.getStatusCode());
    }
}
