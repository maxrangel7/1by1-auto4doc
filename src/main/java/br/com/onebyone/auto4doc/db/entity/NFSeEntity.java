package br.com.onebyone.auto4doc.db.entity;

import br.com.onebyone.auto4doc.db.model.UploadStatus;
import br.com.onebyone.auto4doc.model.transformation.SourceModel;
import br.com.onebyone.auto4doc.util.SheetColumnName;
import br.com.onebyone.auto4doc.util.SheetName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.NotFound;
import org.hibernate.annotations.NotFoundAction;
import org.springframework.format.annotation.DateTimeFormat;

import javax.persistence.*;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;

@Getter
@Setter
@RequiredArgsConstructor
@Entity
@SheetName(name = "NFS-e")
@Table(name = "nfse_tab")
public class NFSeEntity implements Serializable, SourceModel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    @SheetColumnName(name = "ID")
    private Long id;

    @Column(name = "tomador")
    @SheetColumnName(name = "Tomador")
    private String estabelecimento;

    @Column(name = "prestador")
    @SheetColumnName(name = "Prestador")
    private String prestador;

    @Column(name = "numero")
    @SheetColumnName(name = "Número da Nota")
    private String numeroNota;

    @Column(name = "serie")
    @SheetColumnName(name = "Série")
    private String serie;

    @Column(name = "dh_emissao")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    @SheetColumnName(name = "Data/Hora Emissão", datePattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime dhEmissao;

    @Column(name = "dh_recepcao")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    @SheetColumnName(name = "Data/Hora Recepção", datePattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime dhRecepcao;

    @Column(name = "descricao")
    @SheetColumnName(name = "Descrição")
    private String descricao;

    @Column(name = "forma_pagamento")
    @SheetColumnName(name = "Forma de Pagamento")
    private String formaPagamento;

    @Column(name = "ind_cancelada")
    @SheetColumnName(name = "Cancelada")
    private String cancelada;

    @Column(name = "iss_retido")
    @SheetColumnName(name = "ISS Retido")
    private String issRetido;

    @JsonProperty("codigoServico")
    @Column(name = "codigo_servico")
    @SheetColumnName(name = "Codigo servico")
    private String servico;

    @JsonProperty("codigoServicoLC116")
    @Column(name = "codigo_servico_lc116")
    @SheetColumnName(name = "Codigo servico LC116")
    private String servicoLC116;

    @Column(name = "vlr_servico")
    @SheetColumnName(name = "Valor Serviço")
    private double valorServico;

    @Column(name = "vlr_deducao")
    @SheetColumnName(name = "Valor Dedução")
    private double valorDeducao;

    @Column(name = "vlr_nota")
    @SheetColumnName(name = "Valor Nota")
    private double valorNota;

    @Column(name = "aliq_iss")
    @SheetColumnName(name = "Alíquota ISS")
    private double aliqIss;

    @Column(name = "vlr_iss")
    @SheetColumnName(name = "Valor ISS")
    private double valorIss;

    @Column(name = "vlr_pis")
    @SheetColumnName(name = "Valor PIS")
    private double valorPis;

    @Column(name = "vlr_cofins")
    @SheetColumnName(name = "Valor Cofins")
    private double valorCofins;

    @Column(name = "vlr_csll")
    @SheetColumnName(name = "Valor CSLL")
    private double valorCsll;

    @Column(name = "vlr_irrf")
    @SheetColumnName(name = "Valor IRRF")
    private double valorIrrf;

    @Column(name = "vlr_inss")
    @SheetColumnName(name = "Valor INSS")
    private double valorInss;

    @Column(name = "vlr_cbs")
    @SheetColumnName(name = "Valor CBS")
    private double valorCbs;

    @Column(name = "vlr_ibs")
    @SheetColumnName(name = "Valor IBS")
    private double valorIbs;

    @Column(name = "vlr_pcc")
    @SheetColumnName(name = "Valor PCC")
    private double valorPcc;

    @Column(name = "rps_serie")
    @SheetColumnName(name = "RPS Série")
    private String rpsSerie;

    @Column(name = "rps_numero")
    @SheetColumnName(name = "RPS Número")
    private String rpsNumero;

    @Column(name = "codigo_verificacao")
    @SheetColumnName(name = "Código de Verificação")
    private String codigoVerificacao;

    @Column(name = "caminho_pdf")
    private String caminhoPDF;

    @SheetColumnName(name = "Ordem servico")
    @Column(name = "ordem_servico")
    private String ordemServico;

    @SheetColumnName(name = "Ordem servico linha")
    @Column(name = "ordem_servico_linha")
    private String ordemServicoLinha;

    @Column(name = "status")
    @SheetColumnName(name = "Status")
    @Enumerated(EnumType.STRING)
    private UploadStatus status;

    @SheetColumnName(name = "Codigo mensagem")
    @OneToOne
    @JoinColumn(name = "codigo_mensagem", referencedColumnName = "codigo")
    @NotFound(action = NotFoundAction.IGNORE)
    private MensagemEntity mensagem;

    @Column(name = "observacao")
    @SheetColumnName(name = "Observação")
    private String observacao;

    @Column(name = "dh_previsao_pagamento")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    @SheetColumnName(name = "Data Previsão de Pagamento", datePattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime dhPrevisaoPagamento;

    @OneToOne
    @JoinColumn(name = "upload_id", referencedColumnName = "id")
    @NotFound(action = NotFoundAction.IGNORE)
    @JsonIgnore
    private UploadEntity upload;

    @OneToOne
    @JoinColumn(name = "cod_municipio", referencedColumnName = "codigo")
    private MunicipioEntity municipio;

    @Column(name = "dh_ultima_alteracao_prestador")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime dhUltimaAlteracaoPrestador;

    @Column(name = "ind_baixado", insertable = false)
    private String indBaixado;

    @Column(name = "ind_integrado", insertable = false)
    private String indIntegrado;

    @Column(name = "protocolo_recepcao")
    private String protocoloRecepcao;

    @Column(name = "ind_possui_cce")
    private String indPossuiCce;

    @Transient
    private boolean danfse;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NFSeEntity that = (NFSeEntity) o;
        return Double.compare(valorServico, that.valorServico) == 0 && Double.compare(valorDeducao, that.valorDeducao) == 0 && Double.compare(valorNota, that.valorNota) == 0 && Double.compare(aliqIss, that.aliqIss) == 0 && Double.compare(valorIss, that.valorIss) == 0 && Double.compare(valorPis, that.valorPis) == 0 && Double.compare(valorCofins, that.valorCofins) == 0 && Double.compare(valorCsll, that.valorCsll) == 0 && Double.compare(valorIrrf, that.valorIrrf) == 0 && Double.compare(valorInss, that.valorInss) == 0 && Double.compare(valorCbs, that.valorCbs) == 0 && Double.compare(valorIbs, that.valorIbs) == 0 && Double.compare(valorPcc, that.valorPcc) == 0 && Objects.equals(id, that.id) && Objects.equals(estabelecimento, that.estabelecimento) && Objects.equals(prestador, that.prestador) && Objects.equals(numeroNota, that.numeroNota) && Objects.equals(serie, that.serie) && Objects.equals(dhEmissao, that.dhEmissao) && Objects.equals(dhRecepcao, that.dhRecepcao) && Objects.equals(descricao, that.descricao) && Objects.equals(formaPagamento, that.formaPagamento) && Objects.equals(cancelada, that.cancelada) && Objects.equals(issRetido, that.issRetido) && Objects.equals(servico, that.servico) && Objects.equals(servicoLC116, that.servicoLC116) && Objects.equals(rpsSerie, that.rpsSerie) && Objects.equals(rpsNumero, that.rpsNumero) && Objects.equals(codigoVerificacao, that.codigoVerificacao) && Objects.equals(caminhoPDF, that.caminhoPDF) && Objects.equals(ordemServico, that.ordemServico) && Objects.equals(ordemServicoLinha, that.ordemServicoLinha) && status == that.status && Objects.equals(mensagem, that.mensagem) && Objects.equals(observacao, that.observacao) && Objects.equals(dhPrevisaoPagamento, that.dhPrevisaoPagamento) && Objects.equals(upload, that.upload) && Objects.equals(municipio, that.municipio) && Objects.equals(dhUltimaAlteracaoPrestador, that.dhUltimaAlteracaoPrestador) && Objects.equals(indBaixado, that.indBaixado) && Objects.equals(indIntegrado, that.indIntegrado) && Objects.equals(protocoloRecepcao, that.protocoloRecepcao) && Objects.equals(indPossuiCce, that.indPossuiCce);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, estabelecimento, prestador, numeroNota, serie, dhEmissao, dhRecepcao, descricao, formaPagamento, cancelada, issRetido, servico, servicoLC116, valorServico, valorDeducao, valorNota, aliqIss, valorIss, valorPis, valorCofins, valorCsll, valorIrrf, valorInss, valorCbs, valorIbs, valorPcc, rpsSerie, rpsNumero, codigoVerificacao, caminhoPDF, ordemServico, ordemServicoLinha, status, mensagem, observacao, dhPrevisaoPagamento, upload, municipio, dhUltimaAlteracaoPrestador, indBaixado, indIntegrado, protocoloRecepcao, indPossuiCce);
    }
}