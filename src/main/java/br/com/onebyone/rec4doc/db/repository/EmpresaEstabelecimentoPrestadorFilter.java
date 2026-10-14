package br.com.onebyone.rec4doc.db.repository;

import lombok.*;

@Data
public class EmpresaEstabelecimentoPrestadorFilter {
    private String id;
    private String empresa;
    private String estabelecimento;
    private String prestador;
    private boolean uploadBloqueado;
}
