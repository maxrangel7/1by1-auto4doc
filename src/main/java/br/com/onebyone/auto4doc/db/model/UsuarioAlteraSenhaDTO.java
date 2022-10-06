package br.com.onebyone.auto4doc.db.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class UsuarioAlteraSenhaDTO {
    @JsonProperty(required = true)
    private String novaSenha;
    @JsonProperty(required = true)
    private String senhaAtual;
}
