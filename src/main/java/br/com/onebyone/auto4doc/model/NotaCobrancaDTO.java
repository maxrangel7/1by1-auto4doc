package br.com.onebyone.auto4doc.model;

import br.com.onebyone.auto4doc.model.transformation.DestinationModel;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonRootName;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.SneakyThrows;
import lombok.ToString;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.List;

@Slf4j
@Getter
@Setter
@ToString
@Builder
@JsonRootName(value = "notaCobranca")
@JacksonXmlRootElement(localName = "notaCobranca")
public class NotaCobrancaDTO implements DestinationModel {
    @JacksonXmlProperty(localName = "id")
    private Long id;

    @JacksonXmlElementWrapper(useWrapping = false)
    @JacksonXmlProperty(localName = "fornecedor")
    @JsonProperty("fornecedor")
    private FornecedorDTO fornecedor;

    @JacksonXmlElementWrapper(useWrapping = false)
    @JacksonXmlProperty(localName = "cliente")
    @JsonProperty("estabelecimento")
    private ClienteDTO cliente;

    @JacksonXmlProperty(localName = "numero_nota")
    private String numeroNota;

    @JacksonXmlProperty(localName = "data_emissao")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private String dataEmissao;

    @JacksonXmlProperty(localName = "data_vencimento")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private String dataVencimento;

    @JacksonXmlProperty(localName = "valor_total")
    private double valorTotal;

    @JacksonXmlProperty(localName = "caminho_pdf")
    @JsonProperty("caminho_pdf")
    private String caminhoPDF;

    @JacksonXmlProperty(localName = "protocolo_recepcao")
    private String protocoloRecepcao;

    @JacksonXmlProperty(localName = "status")
    private String status;

    @JacksonXmlElementWrapper(useWrapping = false)
    @JacksonXmlProperty(localName = "mensagem")
    private MensagemDTO mensagem;

    @JacksonXmlProperty(localName = "pedido_cliente")
    private String pedidoCliente;

    @JacksonXmlProperty(localName = "periodo_inicial")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private String periodoInicial;

    @JacksonXmlProperty(localName = "periodo_final")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private String periodoFinal;

    @JacksonXmlProperty(localName = "numero_contrato")
    private String numeroContrato;

    @JacksonXmlElementWrapper(localName = "itens")
    @JacksonXmlProperty(localName = "item")
    private List<NotaCobrancaItemXmlDTO> itens;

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
