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
@JsonRootName(value = "fornecedor")
public class FornecedorDTO {
    @JacksonXmlProperty(localName = "cpf_cnpj")
    private String cpf_cnpj;

    @JacksonXmlProperty(localName = "nome")
    private String nome;
}
