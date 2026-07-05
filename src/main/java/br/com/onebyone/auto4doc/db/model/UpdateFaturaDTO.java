package br.com.onebyone.auto4doc.db.model;

import br.com.onebyone.auto4doc.model.MensagemDTO;
import lombok.Data;

@Data
public class UpdateFaturaDTO {
    private String id;
    private String status;
    private String valorTotal;
    private String valorBruto;
    private String valorDesconto;
    private MensagemDTO mensagem;
    private String observacao;
    private String indBaixado;
    private String indIntegrado;
}
