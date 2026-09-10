package br.com.onebyone.rec4doc.db.model;

import br.com.onebyone.rec4doc.model.MensagemDTO;
import lombok.Data;

@Data
public class UpdateBoletoDTO {
    private String id;
    private String status;
    private String codigoBarras;
    private String carteira;
    private String valorDocumento;
    private String valorMulta;
    private String valorCobrado;
    private String valorAcrescimo;
    private String valorDesconto;
    private String valorDeducao;
    private String aceite;
    private MensagemDTO mensagem;
    private String indBaixado;
    private String indIntegrado;
}