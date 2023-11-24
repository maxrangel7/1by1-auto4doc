package br.com.onebyone.auto4doc.db.entity;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Type;

import javax.persistence.*;
import java.io.Serializable;
import java.util.*;

@Getter
@Setter
@ToString
@Entity
@Table(name = "nota_debito_tab")
public class NotaDebitoEntity implements Serializable {
    private static final long serialVersionUID = -2338626292552177485L;

    @Id
    @Type(type = "uuid-char")
    private UUID id = UUID.randomUUID();
    private String estabelecimento;
    private String fornecedor;
    private String numero;
    @Column(name = "dh_emissao")
    private Date dhEmissao;
    @Column(name = "vlr_nd")
    private double valorND;
    @Column(name = "ind_requisitante")
    private String  indRequisitante;
    @Column(name = "ind_aprovador")
    private String  indAprovador;

    @OneToMany(cascade = CascadeType.ALL, fetch = FetchType.EAGER, orphanRemoval = true)
    @JoinColumn(name = "nd_id")
    @ToString.Exclude
    private List<NotaDebitoItemEntity> items = new ArrayList<>();

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NotaDebitoEntity that = (NotaDebitoEntity) o;
        return Double.compare(that.valorND, valorND) == 0 && Objects.equals(id, that.id) && Objects.equals(estabelecimento, that.estabelecimento) && Objects.equals(fornecedor, that.fornecedor) && Objects.equals(numero, that.numero) && Objects.equals(dhEmissao, that.dhEmissao) && Objects.equals(indRequisitante, that.indRequisitante) && Objects.equals(indAprovador, that.indAprovador) && Objects.equals(items, that.items);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, estabelecimento, fornecedor, numero, dhEmissao, valorND, indRequisitante, indAprovador, items);
    }
}
