package br.com.onebyone.auto4doc.db.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import javax.persistence.*;
import java.io.Serializable;
import java.time.LocalDate;

@Data
@Entity
@Table(name = "nfse_tab")
public class NotaFiscalEntity implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_nota")
    @JsonIgnore
    private Long idNota;

    /*@JsonProperty("cnpjCpfEmp")
    @ManyToOne
    @JoinColumn(name = "cnpjcpf_emp")
    private EmpresaEntity empresa*/;

    @JsonProperty("cnpjCpfEst")
    @ManyToOne
    @JoinColumn(name = "tomador")
    private EstabelecimentoEntity estabelecimento;

    @JsonProperty("cnpjCpfPrestador")
    @ManyToOne
    @JoinColumn(name = "prestador")
    private PrestadorEntity prestador;

    @Column(name = "numero_nota")
    @JsonProperty("numeroNota")
    private Long numeroNota;

    @Column(name = "serie")
    @JsonProperty("serie")
    private String serie;

    @Column(name = "vlr_nota")
    @JsonProperty("valorNota")
    private double valorNota;

    @Column(name = "deducao")
    @JsonProperty("deducao")
    private double deducao;

    @Column(name = "vlr_servico")
    @JsonProperty("valorServico")
    private double valorServico;

    @Column(name = "dh_emissao")
    @JsonProperty("dhEmissao")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate dhEmissao;

    @Column(name = "descricao")
    @JsonProperty("descricao")
    private String descricao;

    @Column(name = "codigo_servico")
    @JsonProperty("codigoServico")
    private double codigoServico;

    @Column(name = "cancelada")
    @JsonProperty("cancelada")
    private String cancelada;

    @Column(name = "iss_retido")
    @JsonProperty("issretido")
    private String issRetido;

    @Column(name = "aliq_iss")
    @JsonProperty("aliqiss")
    private double aliqIss;

    @Column(name = "vlr_iss")
    @JsonProperty("valoriss")
    private double valorIss;

    @Column(name = "vlr_pis")
    @JsonProperty("valorpis")
    private double valorPis;

    @Column(name = "vlr_cofins")
    @JsonProperty("valorcofins")
    private double valorCofins;

    @Column(name = "vlr_csll")
    @JsonProperty("valorcsll")
    private double valorCsll;

    @Column(name = "vlr_irrf")
    @JsonProperty("valorirrf")
    private double valorIrrf;

    @Column(name = "vlr_inss")
    @JsonProperty("valorinss")
    private double valorInss;

    @Column(name = "serie_rps")
    @JsonProperty("serieRps")
    private String serieRps;

    @Column(name = "rps")
    @JsonProperty("rps")
    private int rps;

    @Column(name = "codigo_verificacao")
    @JsonProperty("codigoVerificacao")
    private String codigoVerificacao;

    @Column(name = "nome_pdf")
    @JsonProperty("nomePdf")
    private String arquivoPDF;

}