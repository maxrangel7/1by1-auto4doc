package br.com.onebyone.rec4doc.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class NFeEventoDTO {
    @JsonProperty("evento_nfe")
    private String eventoNfe;
    private String protocolo;
    @JsonProperty("dh_autorizacao")
    private String dhAutorizacao;
}
