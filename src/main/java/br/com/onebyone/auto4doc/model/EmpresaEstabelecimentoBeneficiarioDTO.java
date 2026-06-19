package br.com.onebyone.auto4doc.model;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
@Builder
public class EmpresaEstabelecimentoBeneficiarioDTO {
    String empresa;
    String estabelecimento;
    String beneficiario;
    String beneficiarioNome;
    boolean uploadBloqueado;
}
