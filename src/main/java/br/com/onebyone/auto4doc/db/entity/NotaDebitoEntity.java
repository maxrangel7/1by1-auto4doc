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
import org.hibernate.annotations.Type;

import javax.persistence.*;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Getter
@Setter
@RequiredArgsConstructor
@ToString
@Entity
@SheetName(name = "Nota Débito")
@Table(name = "nota_debito_tab")
public class NotaDebitoEntity implements Serializable, SourceModel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    @SheetColumnName(name = "ID")
    private Long id;

    @Column(name = "estabelecimento")
    @SheetColumnName(name = "Estabelecimento")
    private String estabelecimento;

    @Column(name = "fornecedor")
    @SheetColumnName(name = "Fornecedor")
    private String fornecedor;

    @Column(name = "numero")
    @SheetColumnName(name = "Número da Nota")
    private String numeroNota;

    @Column(name = "dh_emissao")
    @SheetColumnName(name = "Data de Emissão")
    private LocalDate dhEmissao;

    @Column(name = "data_upload")
    @SheetColumnName(name = "Data de Upload")
    private LocalDateTime dataUpload;

    @Column(name = "data_vencimento")
    @SheetColumnName(name = "Data de Vencimento")
    private LocalDate dataVencimento;

    @Column(name = "vlr_nd")
    private double valorND;

    @Column(name = "ind_requisitante")
    private String  indRequisitante;

    @Column(name = "ind_aprovador")
    private String  indAprovador;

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

    @OneToMany(cascade = CascadeType.ALL, fetch = FetchType.EAGER, orphanRemoval = true)
    @JoinColumn(name = "nd_id")
    @ToString.Exclude
    private List<NotaDebitoItemEntity> items = new ArrayList<>();

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NotaDebitoEntity that = (NotaDebitoEntity) o;
        return Double.compare(that.valorND, valorND) == 0 && Objects.equals(id, that.id) && Objects.equals(estabelecimento, that.estabelecimento) && Objects.equals(fornecedor, that.fornecedor) && Objects.equals(numeroNota, that.numeroNota) && Objects.equals(dhEmissao, that.dhEmissao) && Objects.equals(dataUpload, that.dataUpload) && Objects.equals(dataVencimento, that.dataVencimento) && Objects.equals(indRequisitante, that.indRequisitante) && Objects.equals(indAprovador, that.indAprovador) && Objects.equals(items, that.items) && Objects.equals(caminhoPDF, that.caminhoPDF) && status == that.status && Objects.equals(mensagem, that.mensagem) && Objects.equals(upload, that.upload) && Objects.equals(indBaixado, that.indBaixado) && Objects.equals(indIntegrado, that.indIntegrado) && Objects.equals(protocoloRecepcao, that.protocoloRecepcao);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, estabelecimento, fornecedor, numeroNota, dhEmissao, dataUpload, dataVencimento, valorND, indRequisitante, indAprovador, items, caminhoPDF, status, mensagem, upload, indBaixado, indIntegrado, protocoloRecepcao);
    }
}
