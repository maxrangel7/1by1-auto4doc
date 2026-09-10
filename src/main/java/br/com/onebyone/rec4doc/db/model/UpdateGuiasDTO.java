package br.com.onebyone.rec4doc.db.model;

import br.com.onebyone.rec4doc.model.MensagemDTO;
import lombok.Data;

@Data
public class UpdateGuiasDTO {
    private String id;
    private String status;
    private String codigoNumerico;
    private String valorDocumento;
    private String valorMulta;
    private String valorReceita;
    private String valorAcrescimo;
    private String valorJuros;
    private String valorDeducoes;
    private String valorCobrado;
    private MensagemDTO mensagem;
    private String indBaixado;
    private String indIntegrado;
}