package br.com.onebyone.auto4doc.model;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@Builder
public class FaturaResponseDTO {
    private Long id;
    private UUID uploadId;
    private String fornecedor;
    private String cliente;
    private String numeroFatura;
    private LocalDate dataEmissao;
    private LocalDate dataVencimento;
    private double valorTotal;
    private String status;
    private String caminhoPDF;
    private String protocoloRecepcao;
    private String codigoMensagem;
    private String descricaoMensagem;
}
