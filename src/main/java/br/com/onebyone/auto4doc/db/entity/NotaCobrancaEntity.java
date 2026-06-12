package br.com.onebyone.auto4doc.db.entity;

import br.com.onebyone.auto4doc.db.model.UploadStatus;
import br.com.onebyone.auto4doc.model.transformation.SourceModel;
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
@Table(name = "nota_cobranca_tab")
public class NotaCobrancaEntity implements Serializable, SourceModel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "fornecedor")
    private String fornecedor;

    @Column(name = "cliente")
    private String estabelecimento;

    @Column(name = "numero_nota")
    private String numeroNota;

    @Column(name = "data_emissao")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate dataEmissao;

    @Column(name = "data_vencimento")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate dataVencimento;

    @Column(name = "data_upload")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime dataUpload;

    @Column(name = "vlr_total")
    private double valorTotal;

    @Column(name = "status")
    @Enumerated(EnumType.STRING)
    private UploadStatus status;

    @Column(name = "caminho_pdf")
    private String caminhoPDF;

    @OneToOne
    @JoinColumn(name = "upload_id", referencedColumnName = "id")
    @NotFound(action = NotFoundAction.IGNORE)
    @JsonIgnore
    private UploadEntity upload;

    @OneToOne
    @JoinColumn(name = "codigo_mensagem", referencedColumnName = "codigo")
    @NotFound(action = NotFoundAction.IGNORE)
    private MensagemEntity mensagem;

    @Column(name = "protocolo_recepcao")
    private String protocoloRecepcao;

    @Column(name = "pedido_cliente")
    private String pedidoCliente;

    @Column(name = "periodo_inicial")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate periodoInicial;

    @Column(name = "periodo_final")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate periodoFinal;

    @Column(name = "numero_contrato")
    private String numeroContrato;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NotaCobrancaEntity that = (NotaCobrancaEntity) o;
        return Double.compare(valorTotal, that.valorTotal) == 0
                && Objects.equals(id, that.id)
                && Objects.equals(fornecedor, that.fornecedor)
                && Objects.equals(estabelecimento, that.estabelecimento)
                && Objects.equals(numeroNota, that.numeroNota)
                && Objects.equals(dataEmissao, that.dataEmissao)
                && Objects.equals(dataVencimento, that.dataVencimento)
                && Objects.equals(dataUpload, that.dataUpload)
                && status == that.status
                && Objects.equals(caminhoPDF, that.caminhoPDF)
                && Objects.equals(upload, that.upload)
                && Objects.equals(mensagem, that.mensagem)
                && Objects.equals(protocoloRecepcao, that.protocoloRecepcao)
                && Objects.equals(pedidoCliente, that.pedidoCliente)
                && Objects.equals(periodoInicial, that.periodoInicial)
                && Objects.equals(periodoFinal, that.periodoFinal)
                && Objects.equals(numeroContrato, that.numeroContrato);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, fornecedor, estabelecimento, numeroNota, dataEmissao, dataVencimento,
                dataUpload, valorTotal, status, caminhoPDF, upload, mensagem, protocoloRecepcao,
                pedidoCliente, periodoInicial, periodoFinal, numeroContrato);
    }
}
