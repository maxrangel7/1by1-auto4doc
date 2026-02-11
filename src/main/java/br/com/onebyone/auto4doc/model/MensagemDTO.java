package br.com.onebyone.auto4doc.model;

import com.fasterxml.jackson.annotation.JsonRootName;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
@Builder
@JsonRootName(value = "mensagem")
public class MensagemDTO {
    @JacksonXmlProperty(localName = "codigo")
    private String codigo;
    @JacksonXmlProperty(localName = "descricao")
    private String descricao;
}
