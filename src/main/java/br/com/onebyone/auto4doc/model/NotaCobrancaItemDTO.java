package br.com.onebyone.auto4doc.model;

import br.com.onebyone.auto4doc.model.transformation.DestinationModel;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class NotaCobrancaItemDTO implements DestinationModel {
    private Long id;
    private int numeroItem;
    private String descricao;
    private double quantidade;
    private double valorUnitario;
    private double valorTotal;
}
