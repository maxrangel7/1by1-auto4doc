package br.com.onebyone.auto4doc.model;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
@Builder
public class NotaCobrancaItemXmlDTO {
    @JacksonXmlProperty(localName = "numero_item")
    private int numeroItem;

    @JacksonXmlProperty(localName = "descricao")
    private String descricao;

    @JacksonXmlProperty(localName = "quantidade")
    private double quantidade;

    @JacksonXmlProperty(localName = "valor_unitario")
    private double valorUnitario;

    @JacksonXmlProperty(localName = "valor_total")
    private double valorTotal;
}
