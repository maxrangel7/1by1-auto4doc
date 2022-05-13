package br.com.onebyone.auto4doc.db.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.format.annotation.DateTimeFormat;

import javax.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "notas")
public class NotaFiscalEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_Nota")
    @JsonIgnore
    private Long idNota;

    @Column(name = "cnpj_cpf_prestador")
    @JsonProperty("cnpjCpfPrestador")
    private String prestador;

    @Column(name = "cnpj_cpf_tomador")
    @JsonProperty("cnpjCpfTomador")
    private String tomador;

    @Column(name = "numero_nota")
    @JsonProperty("numeroNota")
    private Long numeroNota;

    @Column(name = "serie")
    @JsonProperty("serie")
    private String serie;

    @Column(name = "valor")
    @JsonProperty("valor")
    private double valor;

    @Column(name = "deducao")
    @JsonProperty("deducao")
    private double deducao;

    @Column(name = "valor_servico")
    @JsonProperty("valorServico")
    private double valorServico;

    @Column(name = "dh_emissao")
    @JsonProperty("dhEmissao")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate dhEmissao;

    @Column(name = "forma_pagamento")
    @JsonProperty("formaPagamento")
    private String formaPagamento;

    @Column(name = "descricao")
    @JsonProperty("descricao")
    private String descricao;

    @Column(name = "codigo_servico")
    @JsonProperty("codigoServico")
    private double codigoServico;

    @Column(name = "cancelada")
    @JsonProperty("cancelada")
    private String cancelada;

    @Column(name = "codigo_verificacao")
    @JsonProperty("codigoVerificacao")
    private String codigoVerificacao;

    public Long getIdNota() {
        return idNota;
    }

    public void setIdNota(Long idNota) {
        this.idNota = idNota;
    }

    public String getPrestador() {
        return prestador;
    }

    public void setPrestador(String prestador) {
        this.prestador = prestador;
    }

    public String getTomador() {
        return tomador;
    }

    public void setTomador(String tomador) {
        this.tomador = tomador;
    }

    public Long getNumeroNota() {
        return numeroNota;
    }

    public void setNumeroNota(Long numeroNota) {
        this.numeroNota = numeroNota;
    }

    public String getSerie() {
        return serie;
    }

    public void setSerie(String serie) {
        this.serie = serie;
    }

    public double getValor() {
        return valor;
    }

    public void setValor(double valor) {
        this.valor = valor;
    }

    public double getDeducao() {
        return deducao;
    }

    public void setDeducao(double deducao) {
        this.deducao = deducao;
    }

    public double getValorServico() {
        return valorServico;
    }

    public void setValorServico(double valorServico) {
        this.valorServico = valorServico;
    }

    public LocalDate getDhEmissao() {
        return dhEmissao;
    }

    public void setDhEmissao(LocalDate dhEmissao) {
        this.dhEmissao = dhEmissao;
    }

    public String getFormaPagamento() {
        return formaPagamento;
    }

    public void setFormaPagamento(String formaPagamento) {
        this.formaPagamento = formaPagamento;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public double getCodigoServico() {
        return codigoServico;
    }

    public void setCodigoServico(double codigoServico) {
        this.codigoServico = codigoServico;
    }

    public String getCancelada() {
        return cancelada;
    }

    public void setCancelada(String cancelada) {
        this.cancelada = cancelada;
    }

    public String getCodigoVerificacao() {
        return codigoVerificacao;
    }

    public void setCodigoVerificacao(String codigoVerificacao) {
        this.codigoVerificacao = codigoVerificacao;
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((idNota == null) ? 0 : idNota.hashCode());
        return result;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (obj == null)
            return false;
        if (getClass() != obj.getClass())
            return false;
        NotaFiscalEntity other = (NotaFiscalEntity) obj;
        if (idNota == null) {
            if (other.idNota != null)
                return false;
        } else if (!idNota.equals(other.idNota))
            return false;
        return true;
    }

}
