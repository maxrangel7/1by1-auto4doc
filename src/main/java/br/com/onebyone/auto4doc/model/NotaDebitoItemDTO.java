package br.com.onebyone.auto4doc.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;

@Getter
@Setter
@ToString
@Builder
public class NotaDebitoItemDTO {
    private Long id;
    private String notaDebito_id;
    private int item;
    private String site;
    @JsonFormat(pattern = "yyyy-MM-dd", shape = JsonFormat.Shape.STRING)
    private Date dhDespesa;
    private String descricao;
    private String po;
    private double valorItem;
}
