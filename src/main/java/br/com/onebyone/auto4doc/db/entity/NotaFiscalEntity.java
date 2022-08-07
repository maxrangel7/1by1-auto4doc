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
    @Column(name = "id")
    @JsonIgnore
    private Long idNota;

    @JsonProperty("cnpjCpfEst")
    @ManyToOne
    @JoinColumn(name = "tomador")
    private EstabelecimentoEntity estabelecimento;

    @JsonProperty("cnpjCpfPrestador")
    @ManyToOne
    @JoinColumn(name = "prestador")
    private PrestadorEntity prestador;

    @Column(name = "numero")
    @JsonProperty("numeroNota")
    private Long numeroNota;

    @Column(name = "serie")
    @JsonProperty("serie")
    private String serie;

    @Column(name = "dh_emissao")
    @JsonProperty("dhEmissao")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate dhEmissao;

    @Column(name = "dh_recepcao")
    @JsonProperty("dhRecepcao")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate dhRecepcao;

    @Column(name = "vlr_deducao")
    @JsonProperty("deducao")
    private double valorDeducao;

    @Column(name = "vlr_servico")
    @JsonProperty("valorServico")
    private double valorServico;

    @Column(name = "vlr_nota")
    @JsonProperty("valorNota")
    private double valorNota;

    @Column(name = "descricao")
    @JsonProperty("descricao")
    private String descricao;

    @Column(name = "forma_pagamento")
    @JsonProperty("formaPagamento")
    private String formaPagamento;

    @Column(name = "codigo_servico")
    @JsonProperty("codigoServico")
    private double codigoServico;

    @Column(name = "ind_cancelada")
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

    @Column(name = "rps_serie")
    @JsonProperty("rpsSerie")
    private String rpsSerie;

    @Column(name = "rps_numero")
    @JsonProperty("rpsNumero")
    private int rpsNumero;

    @Column(name = "codigo_verificacao")
    @JsonProperty("codigoVerificacao")
    private String codigoVerificacao;

    @Column(name = "caminho_pdf")
    @JsonProperty("caminhoPdf")
    private String arquivoPDF;

}