package br.com.onebyone.auto4doc.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;
import java.util.List;

@Getter
@Setter
@ToString
@Builder
public class NotaDebitoDTO {
    @JsonProperty(required = true)
    private String id;
    @JsonProperty(required = true)
    private String estabelecimento;
    @JsonProperty(required = true)
    private String fornecedor;
    @JsonProperty(required = true)
    private String numero;
    @JsonProperty(required = true)
    @JsonFormat(pattern = "yyyy-MM-dd", shape = JsonFormat.Shape.STRING)
    private Date dhEmissao;
    @JsonProperty(required = true)
    private double valorND;
    @JsonProperty(required = true)
    private String  indRequisitante;
    @JsonProperty(required = true)
    private String  indAprovador;
    @JsonProperty(required = true)
    private List<NotaDebitoItemDTO> items;
}
