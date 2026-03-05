package br.com.onebyone.auto4doc.db.model;

import br.com.onebyone.auto4doc.model.MensagemDTO;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UpdateNFSeDTO {
    private String id;
    private String status;
    private String codigoVerificacao;
    private String codigoServico;
    private String valorNota;
    private String valorServico;
    private String valorIss;
    private String valorPis;
    private String valorCofins;
    private String valorIrrf;
    private String valorInss;
    private String valorCsll;
    private String valorPcc;
    private String valorCbs;
    private String valorIbs;
    private String valorDeducao;
    private String aliqIss;
    private String cancelada;
    private String issRetido;
    private String ordemServico;
    private String ordemServicoLinha;
    private MensagemDTO mensagem;
    private String observacao;
    private LocalDateTime dhPrevisaoPagamento;
    private String indBaixado;
    private String indIntegrado;
}