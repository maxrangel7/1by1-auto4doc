package br.com.onebyone.auto4doc.model;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
@Builder
public class EmpresaEstabelecimentoPrestadorDTO {
    String empresa;
    String estabelecimento;
    String prestador;
    String prestadorNome;
    boolean uploadBloqueado;
}
