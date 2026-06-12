package br.com.onebyone.auto4doc.db.repository;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class NotaCobrancaFilter {
    private Long id;
    private String fornecedor;
    private String numeroNota;
    private String estabelecimento;
    private String situacao;
    private LocalDateTime dataEmissaoInicio;
    private LocalDateTime dataEmissaoFim;
    private LocalDateTime dataEnvioInicio;
    private LocalDateTime dataEnvioFim;
    private LocalDateTime dhPrevisaoPagamentoInicio;
    private LocalDateTime dhPrevisaoPagamentoFim;
    private Boolean buscaExata;

    public Boolean isBuscaExata() {
        return buscaExata != null && buscaExata;
    }
}
