package br.com.onebyone.auto4doc.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class UsuarioExternoDTO {
    @JsonProperty(required = true)
    private String nome;
    @JsonProperty(required = true)
    private String empresa;
    @JsonProperty(required = true)
    private String email;
    @JsonProperty(required = true)
    private boolean notifica;
    @JsonProperty
    private String empresaUsuarioExterno;
}
