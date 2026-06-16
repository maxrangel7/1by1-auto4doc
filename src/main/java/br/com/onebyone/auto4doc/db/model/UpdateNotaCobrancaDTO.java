package br.com.onebyone.auto4doc.db.model;

import br.com.onebyone.auto4doc.model.MensagemDTO;
import lombok.Data;

@Data
public class UpdateNotaCobrancaDTO {
    private String status;
    private MensagemDTO mensagem;
    private String observacao;
}
