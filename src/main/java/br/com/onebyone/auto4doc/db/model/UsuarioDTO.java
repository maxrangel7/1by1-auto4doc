package br.com.onebyone.auto4doc.db.model;

import lombok.Data;

@Data
public class UsuarioDTO {
    private String email;
    private String novaSenha;
    private String velhaSenha;
}
