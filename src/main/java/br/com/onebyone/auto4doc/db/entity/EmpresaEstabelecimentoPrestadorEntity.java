package br.com.onebyone.auto4doc.db.entity;

import br.com.onebyone.auto4doc.db.model.EmpEstabPrestId;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import javax.persistence.*;

@Getter
@Setter
@ToString
@RequiredArgsConstructor
@Entity
@Table(name = "emp_estab_prest_tab")
public class EmpresaEstabelecimentoPrestadorEntity {
    @EmbeddedId
    private EmpEstabPrestId id;

    @Column(name = "upload_bloqueado")
    private boolean uploadBloqueado;

    public EmpresaEstabelecimentoPrestadorEntity(EmpEstabPrestId id, boolean uploadBloqueado) {
        this.id = id;
        this.uploadBloqueado = uploadBloqueado;
    }
}
