package br.com.onebyone.auto4doc.db.entity;

import br.com.onebyone.auto4doc.util.SheetColumnName;
import br.com.onebyone.auto4doc.util.SheetName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import javax.persistence.*;
import java.io.Serializable;
import java.time.LocalDate;

@Data
@Entity
@SheetName(name = "Nota Fiscal")
@Table(name = "nfse_tab")
public class NFSeEntity implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    @JsonIgnore
    @SheetColumnName(name = "Id da Nota")
    private Long idNota;

    @JsonProperty("tomador")
    @ManyToOne
    @JoinColumn(name = "tomador")
    @SheetColumnName(isChild = true)
    private EstabelecimentoEntity estabelecimento;

    @JsonProperty("prestador")
    @ManyToOne
    @JoinColumn(name = "prestador")
    private PrestadorEntity prestador;

    @JsonProperty("codigoServico")
    @ManyToOne
    @JoinColumn(name = "codigo_servico", referencedColumnName = "codigo")
    @SheetColumnName(isChild = true)
    private ServicoEntity servico;

    @Column(name = "numero")
    @JsonProperty("numeroNota")
    @SheetColumnName(name = "Número da Nota")
    private Long numeroNota;

    @Column(name = "serie")
    @JsonProperty("serie")
    @SheetColumnName(name = "Série")
    private String serie;

    @Column(name = "dh_emissao")
    @JsonProperty("dhEmissao")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @SheetColumnName(name = "Data/Hora Emissão")
    private LocalDate dhEmissao;

    @Column(name = "dh_recepcao")
    @JsonProperty("dhRecepcao")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @SheetColumnName(name = "Data/Hora Recepção")
    private LocalDate dhRecepcao;

    @Column(name = "vlr_deducao")
    @JsonProperty("deducao")
    @SheetColumnName(name = "Valor Dedução")
    private double valorDeducao;

    @Column(name = "vlr_servico")
    @JsonProperty("valorServico")
    @SheetColumnName(name = "Valor Serviço")
    private double valorServico;

    @Column(name = "vlr_nota")
    @JsonProperty("valorNota")
    @SheetColumnName(name = "Valor Nota")
    private double valorNota;

    @Column(name = "descricao")
    @JsonProperty("descricao")
    @SheetColumnName(name = "Descrição")
    private String descricao;

    @Column(name = "forma_pagamento")
    @JsonProperty("formaPagamento")
    @SheetColumnName(name = "Forma de Pagamento")
    private String formaPagamento;

    @Column(name = "ind_cancelada")
    @JsonProperty("cancelada")
    @SheetColumnName(name = "Cancelada")
    private String cancelada;

    @Column(name = "iss_retido")
    @JsonProperty("issretido")
    @SheetColumnName(name = "ISS Retido")
    private String issRetido;

    @Column(name = "aliq_iss")
    @JsonProperty("aliqiss")
    @SheetColumnName(name = "Alíquota ISS")
    private double aliqIss;

    @Column(name = "vlr_iss")
    @JsonProperty("valoriss")
    @SheetColumnName(name = "Valor ISS")
    private double valorIss;

    @Column(name = "vlr_pis")
    @JsonProperty("valorpis")
    @SheetColumnName(name = "Valor PIS")
    private double valorPis;

    @Column(name = "vlr_cofins")
    @JsonProperty("valorcofins")
    @SheetColumnName(name = "Valor Cofins")
    private double valorCofins;

    @Column(name = "vlr_csll")
    @JsonProperty("valorcsll")
    @SheetColumnName(name = "Valor CSLL")
    private double valorCsll;

    @Column(name = "vlr_irrf")
    @JsonProperty("valorirrf")
    @SheetColumnName(name = "Valor IRRF")
    private double valorIrrf;

    @Column(name = "vlr_inss")
    @JsonProperty("valorinss")
    @SheetColumnName(name = "Valor INSS")
    private double valorInss;

    @Column(name = "rps_serie")
    @JsonProperty("rpsSerie")
    @SheetColumnName(name = "RPS Série")
    private String rpsSerie;

    @Column(name = "rps_numero")
    @JsonProperty("rpsNumero")
    @SheetColumnName(name = "RPS Número")
    private int rpsNumero;

    @Column(name = "codigo_verificacao")
    @JsonProperty("codigoVerificacao")
    @SheetColumnName(name = "Código de Verificação")
    private String codigoVerificacao;

    @Column(name = "caminho_pdf")
    @JsonProperty("caminhoPdf")
    @SheetColumnName(name = "Link do Arquivo")
    private String arquivoPDF;

}