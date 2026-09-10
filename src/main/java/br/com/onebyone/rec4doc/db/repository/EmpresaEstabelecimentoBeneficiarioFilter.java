package br.com.onebyone.rec4doc.db.repository;

import lombok.*;

@Data
public class EmpresaEstabelecimentoBeneficiarioFilter {
    private String id;
    private String empresa;
    private String estabelecimento;
    private String beneficiario;
    private boolean uploadBloqueado;
}
