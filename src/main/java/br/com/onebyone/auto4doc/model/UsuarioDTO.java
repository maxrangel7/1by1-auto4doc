package br.com.onebyone.auto4doc.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.Set;

@Data
public class UsuarioDTO {
    @JsonProperty(required = true)
    private String nome;
    @JsonProperty(required = true)
    private String email;
    @JsonProperty(required = true)
    private Integer perfil;
    @JsonProperty(required = true)
    private boolean notifica;
    @JsonProperty(required = true)
    private boolean ativo;
    @JsonProperty(required = true)
    private Set<EstabelecimentoDTO> estabelecimentos;
}
