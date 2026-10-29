package br.com.onebyone.rec4doc.model;

import lombok.Data;

@Data
public class ManifestacaoRequest {
    /** id da NFe (nfe_tab.id) OU chave de acesso */
    private String id;
    private String chave;
    /** tipo de manifestação: CIENCIA | CONFIRMACAO | DESCONHECIMENTO | NAO_REALIZADA */
    private String tipo;
    private String justificativa;
}
