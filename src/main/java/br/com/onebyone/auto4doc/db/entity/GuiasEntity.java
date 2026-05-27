package br.com.onebyone.auto4doc.db.entity;

import br.com.onebyone.auto4doc.db.model.UploadStatus;
import br.com.onebyone.auto4doc.model.transformation.SourceModel;
import br.com.onebyone.auto4doc.util.SheetColumnName;
import br.com.onebyone.auto4doc.util.SheetName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.ToString;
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
@ToString
@RequiredArgsConstructor
@Entity
@SheetName(name = "Guias")
@Table(name = "guias_tab")
public class GuiasEntity implements Serializable, SourceModel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    @SheetColumnName(name = "ID")
    private Long id;

    @Column(name = "arrecadador")
    @SheetColumnName(name = "Arrecadador")
    private String arrecadador;

    @Column(name = "contribuinte")
    @SheetColumnName(name = "Contribuinte")
    private String estabelecimento;

    @Column(name = "numero_guia")
    @SheetColumnName(name = "Número da Guia")
    private String numeroGuia;

    @Column(name = "cadastro")
    @SheetColumnName(name = "Cadastro")
    private String cadastro;

    @Column(name = "data_documento")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @SheetColumnName(name = "Data do Documento", datePattern = "yyyy-MM-dd")
    private LocalDate dataDocumento;

    @Column(name = "data_vencimento")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @SheetColumnName(name = "Data do Vencimento", datePattern = "yyyy-MM-dd")
    private LocalDate dataVencimento;

    @Column(name = "data_upload")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    @SheetColumnName(name = "Data do Upload", datePattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime dataUpload;

    @Column(name = "imposto_info")
    @SheetColumnName(name = "Imposto")
    private String impostoInfo;

    @Column(name = "vlr_documento")
    @SheetColumnName(name = "Valor Documento")
    private double valorDocumento;

    @Column(name = "vlr_receita")
    @SheetColumnName(name = "Valor da Receita")
    private double valorReceita;

    @Column(name = "vlr_juros")
    @SheetColumnName(name = "Valor Juros")
    private double valorJuros;

    @Column(name = "vlr_multa")
    @SheetColumnName(name = "Valor Multa")
    private double valorMulta;

    @Column(name = "vlr_acrescimo")
    @SheetColumnName(name = "Valor Acréscimo")
    private double valorAcrescimo;

    @Column(name = "vlr_cobrado")
    @SheetColumnName(name = "Valor Cobrado")
    private double valorCobrado;

    @Column(name = "vlr_deducoes")
    @SheetColumnName(name = "Valor Deduções")
    private double valorDeducoes;

    @Column(name = "status")
    @SheetColumnName(name = "Status")
    @Enumerated(EnumType.STRING)
    private UploadStatus status;

    @Column(name = "codigo_numerico")
    @SheetColumnName(name = "Código Numérico")
    private String codigoNumerico;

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
        GuiasEntity that = (GuiasEntity) o;
        return Double.compare(valorDocumento, that.valorDocumento) == 0 && Double.compare(valorJuros, that.valorJuros) == 0 && Double.compare(valorReceita, that.valorReceita) == 0 && Double.compare(valorMulta, that.valorMulta) == 0 && Double.compare(valorAcrescimo, that.valorAcrescimo) == 0 && Double.compare(valorAcrescimo, that.valorCobrado) == 0 && Double.compare(valorDeducoes, that.valorDeducoes) == 0 && Objects.equals(id, that.id) && Objects.equals(arrecadador, that.arrecadador) && Objects.equals(impostoInfo, that.impostoInfo) && Objects.equals(estabelecimento, that.estabelecimento) && Objects.equals(numeroGuia, that.numeroGuia) && Objects.equals(cadastro, that.cadastro) && Objects.equals(dataDocumento, that.dataDocumento) && Objects.equals(dataVencimento, that.dataVencimento) && Objects.equals(dataUpload, that.dataUpload) && Objects.equals(codigoNumerico, that.codigoNumerico) && Objects.equals(caminhoPDF, that.caminhoPDF) && status == that.status && Objects.equals(mensagem, that.mensagem) && Objects.equals(upload, that.upload) && Objects.equals(indBaixado, that.indBaixado) && Objects.equals(indIntegrado, that.indIntegrado) && Objects.equals(protocoloRecepcao, that.protocoloRecepcao);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, arrecadador, estabelecimento, numeroGuia, cadastro, dataDocumento, dataVencimento, dataUpload, impostoInfo, valorDocumento, valorAcrescimo, valorMulta, valorReceita, valorJuros, valorDeducoes, valorCobrado, codigoNumerico, caminhoPDF, status, mensagem, upload, indBaixado, indIntegrado, protocoloRecepcao);
    }
}
