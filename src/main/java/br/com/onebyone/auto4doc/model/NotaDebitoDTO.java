package br.com.onebyone.auto4doc.model;

import br.com.onebyone.auto4doc.model.transformation.DestinationModel;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonRootName;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;
import lombok.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.Date;
import java.util.List;

@Slf4j
@Getter
@Setter
@ToString
@Builder
@JsonRootName(value = "notaDebito")
@JacksonXmlRootElement(localName = "notaDebito")
public class NotaDebitoDTO implements DestinationModel {
    @JacksonXmlProperty(localName = "id")
    private Long id;

    @JacksonXmlElementWrapper(useWrapping = false)
    @JacksonXmlProperty(localName = "estabelecimento")
    @JsonProperty("estabelecimento")
    private TomadorDTO estabelecimento;

    @JacksonXmlElementWrapper(useWrapping = false)
    @JacksonXmlProperty(localName = "fornecedor")
    @JsonProperty("fornecedor")
    private FornecedorDTO fornecedor;

    @JacksonXmlProperty(localName = "numero")
    private String numero;

    @JacksonXmlProperty(localName = "dh_emissao")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private String dhEmissao;

    @JacksonXmlProperty(localName = "data_vencimento")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private String dataVencimento;

    @JacksonXmlProperty(localName = "valor_nota")
    private double valorND;

    @JacksonXmlProperty(localName = "ind_requisitante")
    private String indRequisitante;

    @JacksonXmlProperty(localName = "ind_aprovador")
    private String indAprovador;

    @JacksonXmlProperty(localName = "caminho_pdf")
    @JsonProperty("caminho_pdf")
    private String caminhoPDF;

    @JacksonXmlProperty(localName = "status")
    private String status;

    @JacksonXmlElementWrapper(useWrapping = false)
    @JacksonXmlProperty(localName = "mensagem")
    private MensagemDTO mensagem;

    @JsonProperty(required = true)
    private List<NotaDebitoItemDTO> items;

    /**
     * Uses Jackson to convert this instance in a XML String
     *
     * @return XML String representing this instance
     */
    @SneakyThrows
    public String asXmlString() {
        ObjectMapper objectMapper = new XmlMapper();
        objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
        return objectMapper.writeValueAsString(this);
    }
}
