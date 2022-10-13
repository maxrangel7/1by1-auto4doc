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
@SheetName(name = "Prestadores")
@Table(name = "prestador_tab")
public class PrestadorEntity implements Serializable {
    @Id
    @Column(name = "CPF_CNPJ")
    @SheetColumnName(name = "CPF/CNPJ")
    private String id;

    @Column(name = "NOME")
    @SheetColumnName(name = "Nome")
    private String nome;

    @Column(name = "ind_upload_bloqueado", columnDefinition="INT(1)")
    @SheetColumnName(name = "Indicador Upload Bloqueado")
    private Boolean indUploadBloqueado = false;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PrestadorEntity that = (PrestadorEntity) o;
        return id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
