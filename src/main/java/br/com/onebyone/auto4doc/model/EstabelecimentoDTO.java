package br.com.onebyone.auto4doc.model;

import lombok.Data;

@Data
public class EstabelecimentoDTO {
    private String id;
    private String nome;
    private String empresaId;
    private String dia;
    private String hora;
    private boolean replicarTodosEstabelecimentos;
}
