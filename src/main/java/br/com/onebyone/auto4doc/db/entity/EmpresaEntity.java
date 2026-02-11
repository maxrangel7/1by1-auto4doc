package br.com.onebyone.auto4doc.db.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import javax.persistence.*;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Getter
@Setter
@ToString
@RequiredArgsConstructor
@Entity
@Table(name = "empresa_tab")
public class EmpresaEntity {
    @Id
    @JsonProperty("id")
    @Column(name = "CPF_CNPJ")
    private String cpfCnpj;

    @Column(name = "NOME")
    private String nome;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "USU_EMP_EST_TAB",
            joinColumns = { @JoinColumn(name = "emp_id") },
            inverseJoinColumns = { @JoinColumn(name = "usu_id") }
    )
    @ToString.Exclude
    private Set<UsuarioEntity> usuario;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "EMP_MUN_TAB",
            joinColumns = { @JoinColumn(name = "cod_empresa") },
            inverseJoinColumns = { @JoinColumn(name = "cod_municipio") }
    )
    private List<MunicipioEntity> municipio;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        EmpresaEntity that = (EmpresaEntity) o;
        return Objects.equals(cpfCnpj, that.cpfCnpj);
    }

    @Override
    public int hashCode() {
        return Objects.hash(cpfCnpj);
    }
}
