package br.com.onebyone.auto4doc.db.entity;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.persistence.*;
import java.io.Serializable;
import java.util.Date;
import java.util.Objects;

@Getter
@Setter
@ToString
@Entity
@Table(name = "nota_debito_item_tab")
public class NotaDebitoItemEntity implements Serializable {
    private static final long serialVersionUID = 7100179587555243994L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "nd_id")
    private String notaDebito_id;
    private int item;
    private String site;
    @Column(name = "dh_despesa")
    private Date dhDespesa;
    private String descricao;
    private String po;
    @Column(name = "vlr_item")
    private double valorItem;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NotaDebitoItemEntity that = (NotaDebitoItemEntity) o;
        return item == that.item && Double.compare(that.valorItem, valorItem) == 0 && Objects.equals(id, that.id) && Objects.equals(notaDebito_id, that.notaDebito_id) && Objects.equals(site, that.site) && Objects.equals(dhDespesa, that.dhDespesa) && Objects.equals(descricao, that.descricao) && Objects.equals(po, that.po);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, notaDebito_id, item, site, dhDespesa, descricao, po, valorItem);
    }
}
