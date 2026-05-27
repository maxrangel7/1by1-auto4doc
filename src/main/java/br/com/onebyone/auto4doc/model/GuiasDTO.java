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
import lombok.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;


@Slf4j
@Getter
@Setter
@ToString
@Builder
@JsonRootName(value = "guias")
@JacksonXmlRootElement(localName = "guias")
public class GuiasDTO implements DestinationModel {
    @JacksonXmlProperty(localName = "id")
    private Long id;

    @JacksonXmlElementWrapper(useWrapping = false)
    @JacksonXmlProperty(localName = "contribuinte")
    @JsonProperty("estabelecimento")
    private ContribuinteDTO contribuinte;

    @JacksonXmlElementWrapper(useWrapping = false)
    @JacksonXmlProperty(localName = "arrecadador")
    @JsonProperty("arrecadador")
    private ArrecadadorDTO arrecadador;

    @JacksonXmlProperty(localName = "numero_guia")
    private String numeroGuia;

    @JacksonXmlProperty(localName = "cadastro")
    private String cadastro;

    @JacksonXmlProperty(localName = "data_documento")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private String dataDocumento;

    @JacksonXmlProperty(localName = "data_vencimento")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private String dataVencimento;

    @JacksonXmlProperty(localName = "imposto_info")
    private String impostoInfo;

    @JacksonXmlProperty(localName = "valor_documento")
    private double valorDocumento;

    @JacksonXmlProperty(localName = "valor_receita")
    private double valorReceita;

    @JacksonXmlProperty(localName = "valor_juros")
    private double valorJuros;

    @JacksonXmlProperty(localName = "valor_multa")
    private double valorMulta;

    @JacksonXmlProperty(localName = "valor_acrescimo")
    private double valorAcrescimo;

    @JacksonXmlProperty(localName = "valor_deducoes")
    private double valorDeducoes;

    @JacksonXmlProperty(localName = "valor_cobrado")
    private double valorCobrado;

    @JacksonXmlProperty(localName = "codigo_numerico")
    private String codigoNumerico;

    @JacksonXmlProperty(localName = "caminho_pdf")
    @JsonProperty("caminho_pdf")
    private String caminhoPDF;

    @JacksonXmlProperty(localName = "status")
    private String status;

    @JacksonXmlElementWrapper(useWrapping = false)
    @JacksonXmlProperty(localName = "mensagem")
    private MensagemDTO mensagem;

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
