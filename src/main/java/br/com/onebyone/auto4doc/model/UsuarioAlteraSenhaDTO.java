package br.com.onebyone.auto4doc.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class UsuarioAlteraSenhaDTO {
    @JsonProperty(required = true)
    private String email;
    private String senha;
    private String novaSenha;
}
