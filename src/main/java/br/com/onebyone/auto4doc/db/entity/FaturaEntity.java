package br.com.onebyone.auto4doc.db.entity;

import br.com.onebyone.auto4doc.db.model.UploadStatus;
import br.com.onebyone.auto4doc.model.transformation.SourceModel;
import br.com.onebyone.auto4doc.util.SheetColumnName;
import br.com.onebyone.auto4doc.util.SheetName;
import com.fasterxml.jackson.annotation.JsonIgnore;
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
@SheetName(name = "Fatura")
@Table(name = "fatura_tab")
public class FaturaEntity implements Serializable, SourceModel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    @SheetColumnName(name = "ID")
    private Long id;

    @Column(name = "fornecedor")
    @SheetColumnName(name = "Fornecedor")
    private String fornecedor;

    @Column(name = "cliente")
    @SheetColumnName(name = "Cliente")
    private String estabelecimento;

    @Column(name = "numero_fatura")
    @SheetColumnName(name = "Número da Fatura")
    private String numeroFatura;

    @Column(name = "data_emissao")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @SheetColumnName(name = "Data de Emissão", datePattern = "yyyy-MM-dd")
    private LocalDate dataEmissao;

    @Column(name = "data_vencimento")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @SheetColumnName(name = "Data do Vencimento", datePattern = "yyyy-MM-dd")
    private LocalDate dataVencimento;

    @Column(name = "data_upload")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    @SheetColumnName(name = "Data do Upload", datePattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime dataUpload;

    @Column(name = "vlr_total")
    @SheetColumnName(name = "Valor Total")
    private double valorTotal;

    @Column(name = "vlr_bruto")
    @SheetColumnName(name = "Valor Bruto")
    private Double valorBruto;

    @Column(name = "vlr_desconto")
    @SheetColumnName(name = "Valor Desconto")
    private Double desconto;

    @Column(name = "status")
    @SheetColumnName(name = "Status")
    @Enumerated(EnumType.STRING)
    private UploadStatus status;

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
        FaturaEntity that = (FaturaEntity) o;
        return Double.compare(valorTotal, that.valorTotal) == 0 && Objects.equals(id, that.id) && Objects.equals(fornecedor, that.fornecedor) && Objects.equals(estabelecimento, that.estabelecimento) && Objects.equals(numeroFatura, that.numeroFatura) && Objects.equals(dataEmissao, that.dataEmissao) && Objects.equals(dataVencimento, that.dataVencimento) && Objects.equals(dataUpload, that.dataUpload) && Objects.equals(valorBruto, that.valorBruto) && Objects.equals(desconto, that.desconto) && status == that.status && Objects.equals(caminhoPDF, that.caminhoPDF) && Objects.equals(indBaixado, that.indBaixado) && Objects.equals(indIntegrado, that.indIntegrado) && Objects.equals(upload, that.upload) && Objects.equals(mensagem, that.mensagem) && Objects.equals(protocoloRecepcao, that.protocoloRecepcao);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, fornecedor, estabelecimento, numeroFatura, dataEmissao, dataVencimento, dataUpload, valorTotal, valorBruto, desconto, status, caminhoPDF, upload, mensagem, indBaixado, indIntegrado, protocoloRecepcao);
    }
}
