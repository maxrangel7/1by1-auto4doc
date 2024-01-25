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

    @SheetColumnName(name = "Pedido")
    @Column(name = "ordem_servico")
    private String ordemServico;

    @Column(name = "status")
    @SheetColumnName(name = "Status")
    @Enumerated(EnumType.STRING)
    private UploadStatus status;

    @SheetColumnName(name = "Codigo mensagem")
    @OneToOne
    @JoinColumn(name = "codigo_mensagem", referencedColumnName = "codigo")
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

    @Column(name = "ind_baixado")
    private String indBaixado;

    @Column(name = "ind_integrado")
    private String indIntegrado;
}