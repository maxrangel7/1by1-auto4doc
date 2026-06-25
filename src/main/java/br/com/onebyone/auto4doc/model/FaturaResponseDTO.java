package br.com.onebyone.auto4doc.model;

import br.com.onebyone.auto4doc.model.transformation.DestinationModel;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@Builder
public class FaturaResponseDTO implements DestinationModel {
    private Long id;
    private UUID uploadId;
    private String fornecedor;
    private String cliente;
    private String numeroFatura;
    private LocalDate dataEmissao;
    private LocalDate dataVencimento;
    private double valorTotal;
    private Double valorBruto;
    private Double desconto;
    private String status;
    private String caminhoPDF;
    private String protocoloRecepcao;
    private String codigoMensagem;
    private String descricaoMensagem;
}
