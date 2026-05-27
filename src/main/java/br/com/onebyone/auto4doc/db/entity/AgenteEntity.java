package br.com.onebyone.auto4doc.db.entity;

import br.com.onebyone.auto4doc.util.SheetColumnName;
import br.com.onebyone.auto4doc.util.SheetName;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;
import java.util.Objects;

@Getter
@Setter
@ToString
@RequiredArgsConstructor
@Entity
@SheetName(name = "Agente")
@Table(name = "agente_tab")
public class AgenteEntity implements Serializable {
    @Id
    @Column(name = "codigo")
    @SheetColumnName(name = "Codigo")
    private String id;

    @Column(name = "NOME")
    @SheetColumnName(name = "Nome/Razao Social")
    private String nome;

    @Column(name = "ind_prestador")
    private String indPrestador = "N";

    @Column(name = "ind_beneficiario")
    private String indBeneficiario = "N";

    @Column(name = "ind_arrecadador")
    private String indArrecadador = "N";

    @Column(name = "ind_fornecedor")
    private String indFornecedor = "N";

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        AgenteEntity that = (AgenteEntity) o;
        return Objects.equals(id, that.id) && Objects.equals(nome, that.nome);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, nome);
    }
}
