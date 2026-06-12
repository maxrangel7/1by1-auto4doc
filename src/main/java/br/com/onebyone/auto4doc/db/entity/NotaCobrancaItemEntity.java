package br.com.onebyone.auto4doc.db.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

import javax.persistence.*;
import java.io.Serializable;
import java.util.Objects;

@Getter
@Setter
@RequiredArgsConstructor
@Entity
@Table(name = "nota_cobranca_item_tab")
public class NotaCobrancaItemEntity implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nota_id")
    private Long notaId;

    @Column(name = "numero_item")
    private int numeroItem;

    private String descricao;

    private double quantidade;

    @Column(name = "vlr_unitario")
    private double valorUnitario;

    @Column(name = "vlr_total")
    private double valorTotal;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NotaCobrancaItemEntity that = (NotaCobrancaItemEntity) o;
        return numeroItem == that.numeroItem
                && Double.compare(that.quantidade, quantidade) == 0
                && Double.compare(that.valorUnitario, valorUnitario) == 0
                && Double.compare(that.valorTotal, valorTotal) == 0
                && Objects.equals(id, that.id)
                && Objects.equals(notaId, that.notaId)
                && Objects.equals(descricao, that.descricao);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, notaId, numeroItem, descricao, quantidade, valorUnitario, valorTotal);
    }
}
