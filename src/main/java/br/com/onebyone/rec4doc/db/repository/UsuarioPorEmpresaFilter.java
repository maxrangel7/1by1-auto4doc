package br.com.onebyone.rec4doc.db.repository;

import lombok.Data;

@Data
public class UsuarioPorEmpresaFilter {
    private String id;
    private String email;
    private String nome;
    private String perfil;
    private String empresa;
}
