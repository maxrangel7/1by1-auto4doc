package br.com.onebyone.auto4doc.db.model;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UpdateNFSeDTO {
    private String status;
    private String codigoMensagem;
    private String descricaoMensagem;
    private String observacao;
    private LocalDateTime dhPrevisaoPagamento;
    private String indBaixado;
    private String indIntegrado;
}
