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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

@Getter
@Setter
@RequiredArgsConstructor
@Entity
@SheetName(name = "Boleto")
@Table(name = "boleto_tab")
public class BoletoEntity implements Serializable, SourceModel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    @SheetColumnName(name = "ID")
    private Long id;

    @Column(name = "beneficiario")
    @SheetColumnName(name = "Beneficiario")
    private String beneficiario;

    @Column(name = "pagador")
    @SheetColumnName(name = "Pagador")
    private String estabelecimento;

    @Column(name = "nosso_numero")
    @SheetColumnName(name = "Nosso Número")
    private String nossoNumero;

    @Column(name = "numero_documento")
    @SheetColumnName(name = "Número do Documento")
    private String numeroDocumento;

    @Column(name = "especie_documento")
    @SheetColumnName(name = "Espécie do Documento")
    private String especieDocumento;

    @Column(name = "especie_moeda")
    @SheetColumnName(name = "Espécie da Moeda")
    private String especieMoeda;

    @Column(name = "data_documento")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @SheetColumnName(name = "Data do Documento", datePattern = "yyyy-MM-dd")
    private LocalDate dataDocumento;

    @Column(name = "data_vencimento")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @SheetColumnName(name = "Data do Vencimento", datePattern = "yyyy-MM-dd")
    private LocalDate dataVencimento;

    @Column(name = "data_processamento")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @SheetColumnName(name = "Data do Processamento", datePattern = "yyyy-MM-dd")
    private LocalDate dataProcessamento;

    @Column(name = "data_upload")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    @SheetColumnName(name = "Data do Upload", datePattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime dataUpload;

    @Column(name = "vlr_documento")
    @SheetColumnName(name = "Valor Documento")
    private double valorDocumento;

    @Column(name = "vlr_cobrado")
    @SheetColumnName(name = "Valor Cobrado")
    private double valorCobrado;

    @Column(name = "vlr_desconto")
    @SheetColumnName(name = "Valor Desconto")
    private double valorDesconto;

    @Column(name = "vlr_deducao")
    @SheetColumnName(name = "Valor Dedução")
    private double valorDeducao;

    @Column(name = "vlr_multa")
    @SheetColumnName(name = "Valor Multa")
    private double valorMulta;

    @Column(name = "vlr_acrescimo")
    @SheetColumnName(name = "Valor Acréscimo")
    private double valorAcrescimo;

    @Column(name = "status")
    @SheetColumnName(name = "Status")
    @Enumerated(EnumType.STRING)
    private UploadStatus status;

    @Column(name = "codigo_barras")
    @SheetColumnName(name = "Código de Barras")
    private String codigoBarras;

    @Column(name = "aceite")
    @SheetColumnName(name = "Aceite")
    private String aceite;

    @Column(name = "carteira")
    @SheetColumnName(name = "Carteira")
    private String carteira;

    @Column(name = "caminho_pdf")
    private String caminhoPDF;

    @OneToOne
    @JoinColumn(name = "upload_id", referencedColumnName = "id")
    @NotFound(action = NotFoundAction.IGNORE)
    @JsonIgnore
    private UploadEntity upload;

    @SheetColumnName(name = "Codigo mensagem")
    @OneToOne
    @JoinColumn(name = "codigo_mensagem", referencedColumnName = "codigo")
    @NotFound(action = NotFoundAction.IGNORE)
    private MensagemEntity mensagem;

    @Column(name = "ind_baixado", insertable = false)
    private String indBaixado;

    @Column(name = "ind_integrado", insertable = false)
    private String indIntegrado;

    @Column(name = "protocolo_recepcao")
    private String protocoloRecepcao;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BoletoEntity that = (BoletoEntity) o;
        return Double.compare(valorDocumento, that.valorDocumento) == 0 && Double.compare(valorDeducao, that.valorDeducao) == 0 && Double.compare(valorCobrado, that.valorCobrado) == 0 && Double.compare(valorDesconto, that.valorDesconto) == 0 && Double.compare(valorMulta, that.valorMulta) == 0 && Double.compare(valorAcrescimo, that.valorAcrescimo) == 0 && Objects.equals(id, that.id) && Objects.equals(beneficiario, that.beneficiario) && Objects.equals(estabelecimento, that.estabelecimento) && Objects.equals(nossoNumero, that.nossoNumero) && Objects.equals(numeroDocumento, that.numeroDocumento) && Objects.equals(especieDocumento, that.especieDocumento) && Objects.equals(especieMoeda, that.especieMoeda) && Objects.equals(dataDocumento, that.dataDocumento) && Objects.equals(dataVencimento, that.dataVencimento) && Objects.equals(dataProcessamento, that.dataProcessamento) && Objects.equals(dataUpload, that.dataUpload) && Objects.equals(codigoBarras, that.codigoBarras) && Objects.equals(aceite, that.aceite) && Objects.equals(carteira, that.carteira) && Objects.equals(caminhoPDF, that.caminhoPDF) && status == that.status && Objects.equals(mensagem, that.mensagem) && Objects.equals(upload, that.upload) && Objects.equals(indBaixado, that.indBaixado) && Objects.equals(indIntegrado, that.indIntegrado) && Objects.equals(protocoloRecepcao, that.protocoloRecepcao);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, beneficiario, estabelecimento, nossoNumero, numeroDocumento, especieDocumento, especieMoeda, dataDocumento, dataVencimento, dataProcessamento, dataUpload,  valorDocumento, valorAcrescimo, valorCobrado, valorMulta, valorDesconto, valorDeducao, codigoBarras, aceite, carteira, caminhoPDF, status, mensagem, upload, indBaixado, indIntegrado, protocoloRecepcao);
    }
}