package br.com.onebyone.auto4doc.db.entity;

import lombok.*;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.util.Base64;

@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "emp_estab_prest_tab")
public class EmpresaEstabelecimentoPrestadorEntity {
    @Id
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    String id;

    @Column(name = "emp_id")
    String empresa;

    @Column(name = "estab_id")
    String estabelecimento;

    @Column(name = "prest_id")
    String prestador;

    @Column(name = "upload_bloqueado")
    private boolean uploadBloqueado;

    public String getId() {
        return new String(Base64.getDecoder().decode(id));
    }

    public void setId(String id) {
        this.id = Base64.getEncoder().encodeToString(id.getBytes());
    }
}
