package br.com.onebyone.rec4doc.db.model;

import br.com.onebyone.rec4doc.model.MensagemDTO;
import lombok.Data;

@Data
public class UpdateNotaDebitoDTO {
    private String id;
    private String status;
    private String valorND;
    private String indAprovador;
    private String indRequisitante;
    private MensagemDTO mensagem;
    private String indBaixado;
    private String indIntegrado;
}