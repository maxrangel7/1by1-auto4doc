package br.com.onebyone.rec4doc.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class NFeDTO {
    private String id;
    @JsonProperty("numero_nota")
    private String numeroNota;
    private String serieNota;
    private String emitente;
    private String destinatario;
    private String manifestacao;
    private String dhEmissao;
    private String valorItem;
    private String status;
    @JsonProperty("chave_acesso")
    private String chaveAcesso;
    private List<NFeEventoDTO> eventos;
    @JsonProperty("dh_recebimento")
    private String dhRecebimento;
    @JsonProperty("cc_e")
    private String ccE;
    private String integracao;
    private String observacao;
}
