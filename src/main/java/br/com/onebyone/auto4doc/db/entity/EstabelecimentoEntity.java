package br.com.onebyone.auto4doc.db.entity;

import br.com.onebyone.auto4doc.util.SheetColumnName;
import br.com.onebyone.auto4doc.util.SheetName;
import com.fasterxml.jackson.annotation.JsonProperty;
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
@SheetName(name = "Estabelecimentos")
@Table(name = "estabelecimento_tab")
public class EstabelecimentoEntity implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @JsonProperty("id")
    @Column(name = "CPF_CNPJ")
    @SheetColumnName(name = "CPF/CNPJ")
    private String cpfCnpj;

    @SheetColumnName(name = "Nome")
    private String nome;

    @Column(name = "EMP_ID")
    @SheetColumnName(name = "ID da Empresa")
    private String empresaId;

    @SheetColumnName(name = "Dia")
    private String dia;

    @SheetColumnName(name = "Hora")
    private String hora;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        EstabelecimentoEntity that = (EstabelecimentoEntity) o;
        return Objects.equals(cpfCnpj, that.cpfCnpj);
    }

    @Override
    public int hashCode() {
        return Objects.hash(cpfCnpj);
    }
}
