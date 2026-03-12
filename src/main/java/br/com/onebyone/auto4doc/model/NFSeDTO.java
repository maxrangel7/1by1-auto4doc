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
@JsonRootName(value = "nfse")
@JacksonXmlRootElement(localName = "nfse")
public class NFSeDTO implements DestinationModel {
    @JacksonXmlProperty(localName = "id")
    private Long id;

    @JacksonXmlElementWrapper(useWrapping = false)
    @JacksonXmlProperty(localName = "tomador")
    @JsonProperty("estabelecimento")
    private TomadorDTO tomador;

    @JacksonXmlElementWrapper(useWrapping = false)
    @JacksonXmlProperty(localName = "prestador")
    private PrestadorDTO prestador;

    @JacksonXmlProperty(localName = "numero_nota")
    private String numeroNota;

    @JacksonXmlProperty(localName = "serie")
    private String serie;

    @JacksonXmlProperty(localName = "dh_emissao")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private String dhEmissao;

    @JacksonXmlProperty(localName = "dh_recepcao")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private String dhRecepcao;

    @JacksonXmlProperty(localName = "dh_previsao_pagamento")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    @JsonProperty("dh_previsao_pagamento")
    private String dhPrevisaoPagamento;

    @JacksonXmlProperty(localName = "descricao")
    private String descricao;

    @JacksonXmlProperty(localName = "forma_pagamento")
    @JsonProperty("forma_pagamento")
    private String formaPagamento;

    @JacksonXmlProperty(localName = "cancelada")
    private String cancelada;

    @JacksonXmlProperty(localName = "iss_retido")
    @JsonProperty("iss_retido")
    private String issRetido;

    @JacksonXmlProperty(localName = "codigo_servico_lc116")
    @JsonProperty("codigo_servico_lc116")
    private String servicoLC116;

    @JacksonXmlProperty(localName = "codigo_servico")
    @JsonProperty("codigo_servico")
    private String servico;

    @JacksonXmlProperty(localName = "valor_servico")
    private double valorServico;

    @JacksonXmlProperty(localName = "valor_deducao")
    @JsonProperty("valor_deducao")
    private double valorDeducao;

    @JacksonXmlProperty(localName = "valor_nota")
    private double valorNota;

    @JacksonXmlProperty(localName = "aliq_iss")
    @JsonProperty("aliq_iss")
    private double aliqIss;

    @JacksonXmlProperty(localName = "valor_iss")
    @JsonProperty("valor_iss")
    private double valorIss;

    @JacksonXmlProperty(localName = "valor_pis")
    @JsonProperty("valor_pis")
    private double valorPis;

    @JacksonXmlProperty(localName = "valor_cofins")
    @JsonProperty("valor_cofins")
    private double valorCofins;

    @JacksonXmlProperty(localName = "valor_csll")
    @JsonProperty("valor_csll")
    private double valorCsll;

    @JacksonXmlProperty(localName = "valor_irrf")
    @JsonProperty("valor_irrf")
    private double valorIrrf;

    @JacksonXmlProperty(localName = "valor_inss")
    @JsonProperty("valor_inss")
    private double valorInss;

    @JacksonXmlProperty(localName = "valor_cbs")
    @JsonProperty("valor_cbs")
    private double valorCbs;

    @JacksonXmlProperty(localName = "valor_ibs")
    @JsonProperty("valor_ibs")
    private double valorIbs;

    @JacksonXmlProperty(localName = "valor_pcc")
    @JsonProperty("valor_pcc")
    private double valorPcc;

    @JacksonXmlProperty(localName = "rps_serie")
    @JsonProperty("rps_serie")
    private String rpsSerie;

    @JacksonXmlProperty(localName = "rps_numero")
    @JsonProperty("rps_numero")
    private String rpsNumero;

    @JacksonXmlProperty(localName = "codigo_verificacao")
    @JsonProperty("codigo_verificacao")
    private String codigoVerificacao;

    @JacksonXmlProperty(localName = "caminho_pdf")
    @JsonProperty("caminho_pdf")
    private String caminhoPDF;

    @JacksonXmlProperty(localName = "status")
    private String status;

    @JacksonXmlProperty(localName = "observacao")
    private String observacao;

    @JacksonXmlElementWrapper(useWrapping = false)
    @JacksonXmlProperty(localName = "municipio")
    private MunicipioDTO municipio;

    @JacksonXmlProperty(localName = "ordem_servico")
    @JsonProperty("ordem_servico")
    private String ordemServico;

    @JacksonXmlProperty(localName = "ordem_servico_linha")
    @JsonProperty("ordem_servico_linha")
    private String ordemServicoLinha;

    @JacksonXmlElementWrapper(useWrapping = false)
    @JacksonXmlProperty(localName = "mensagem")
    private MensagemDTO mensagem;

    @JsonProperty("ind_possui_cce")
    private String indPossuiCce;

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
