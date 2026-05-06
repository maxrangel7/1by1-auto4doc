//package br.com.onebyone.auto4doc.service;
//
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.http.HttpEntity;
//import org.springframework.http.HttpHeaders;
//import org.springframework.http.HttpMethod;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.stereotype.Service;
//import org.springframework.web.client.RestTemplate;
//import org.springframework.web.util.UriComponentsBuilder;
//
//@Slf4j
//@Service
//public class DfeProxyService {
//
//    private final RestTemplate restTemplate;
//
//    @Value("${dfe.base-url}")
//    private String dfeBaseUrl;
//
//    public DfeProxyService(RestTemplate restTemplate) {
//        this.restTemplate = restTemplate;
//    }
//
//    public ResponseEntity<String> consultarEventosDPS(String chaveAcesso, String empresaId) {
//        if (dfeBaseUrl.isEmpty()) {
//            return new ResponseEntity<>("dfe.base-url não configurada.", HttpStatus.INTERNAL_SERVER_ERROR);
//        }
//        dfeBaseUrl = dfeBaseUrl.replaceAll("/+$", "");
//
//        UriComponentsBuilder builder = UriComponentsBuilder
//                .fromHttpUrl(dfeBaseUrl + "/external-api/consultarEventosDPS")
//                .queryParam("chaveAcesso", chaveAcesso == null ? "" : chaveAcesso);
//        if (empresaId != null && !empresaId.isBlank()) {
//            builder.queryParam("empresaId", empresaId);
//        }
//        String uri = builder.toUriString();
//
//        try {
//            ResponseEntity<String> upstream = restTemplate.exchange(
//                    uri,
//                    HttpMethod.GET,
//                    new HttpEntity<>(new HttpHeaders()),
//                    String.class
//            );
//            HttpHeaders out = new HttpHeaders();
//            if (upstream.getHeaders().getContentType() != null) {
//                out.setContentType(upstream.getHeaders().getContentType());
//            }
//            return new ResponseEntity<>(upstream.getBody(), out, upstream.getStatusCode());
//        } catch (Exception e) {
//            log.error("Falha ao consultar eventos DPS no DFE: {}", uri, e);
//            return new ResponseEntity<>("Erro ao contatar o serviço DFE: " + e.getMessage(), HttpStatus.BAD_GATEWAY);
//        }
//    }
//}
