package br.com.onebyone.auto4doc.db.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.time.LocalDateTime;

@Data
@Builder
@Slf4j
@NoArgsConstructor
@Entity
@Table(name = "notas")
public class NotaFiscalEntity {

    @Id
    @Column(name = "id_Nota")
    @JsonProperty("idNota")
    private int idNota;

    @Column(name = "cnpj_cpf_prestador")
    @JsonProperty("cnpjCpfPrestador")
    private String cnpjCpfPrestador;

    @Column(name = "cnpj_cpf_tomador")
    @JsonProperty("cnpjCpfTomador")
    private String tomador;

    @Column(name = "numero_nota")
    @JsonProperty("numeroNota")
    private int numeroNota;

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
    private LocalDateTime dhEmissao;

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

}
