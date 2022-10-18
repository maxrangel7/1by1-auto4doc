package br.com.onebyone.auto4doc.db.entity;

import br.com.onebyone.auto4doc.db.model.EmpEstabPrestId;
import lombok.*;

import javax.persistence.Column;
import javax.persistence.EmbeddedId;
import javax.persistence.Entity;
import javax.persistence.Table;

@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "emp_estab_prest_tab")
public class EmpresaEstabelecimentoPrestadorEntity {
    @EmbeddedId
    private EmpEstabPrestId id;

    @Column(name = "upload_bloqueado")
    private boolean uploadBloqueado;
}
