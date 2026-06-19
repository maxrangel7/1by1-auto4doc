package br.com.onebyone.auto4doc.db.model;

import br.com.onebyone.auto4doc.model.MensagemDTO;
import lombok.Data;

import java.time.LocalDateTime;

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