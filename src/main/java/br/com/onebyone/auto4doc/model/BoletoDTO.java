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
@JsonRootName(value = "boleto")
@JacksonXmlRootElement(localName = "boleto")
public class BoletoDTO implements DestinationModel {
    @JacksonXmlProperty(localName = "id")
    private Long id;

    @JacksonXmlElementWrapper(useWrapping = false)
    @JacksonXmlProperty(localName = "pagador")
    @JsonProperty("estabelecimento")
    private PagadorDTO pagador;

    @JacksonXmlElementWrapper(useWrapping = false)
    @JacksonXmlProperty(localName = "beneficiario")
    @JsonProperty("beneficiario")
    private BeneficiarioDTO beneficiario;

    @JacksonXmlProperty(localName = "nosso_numero")
    private String nossoNumero;

    @JacksonXmlProperty(localName = "numero_documento")
    private String numeroDocumento;

    @JacksonXmlProperty(localName = "especie_documento")
    private String especieDocumento;

    @JacksonXmlProperty(localName = "especie_moeda")
    private String especieMoeda;

    @JacksonXmlProperty(localName = "data_documento")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private String dataDocumento;

    @JacksonXmlProperty(localName = "data_vencimento")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private String dataVencimento;

    @JacksonXmlProperty(localName = "data_processamento")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private String dataProcessamento;

    @JacksonXmlProperty(localName = "valor_documento")
    private double valorDocumento;

    @JacksonXmlProperty(localName = "valor_deducao")
    private double valorDeducao;

    @JacksonXmlProperty(localName = "valor_cobrado")
    private double valorCobrado;

    @JacksonXmlProperty(localName = "valor_desconto")
    private double valorDesconto;

    @JacksonXmlProperty(localName = "valor_multa")
    private double valorMulta;

    @JacksonXmlProperty(localName = "valor_acrescimo")
    private double valorAcrescimo;

    @JacksonXmlProperty(localName = "codigo_barras")
    private String codigoBarras;

    @JacksonXmlProperty(localName = "aceite")
    private String aceite;

    @JacksonXmlProperty(localName = "carteira")
    private String carteira;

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
