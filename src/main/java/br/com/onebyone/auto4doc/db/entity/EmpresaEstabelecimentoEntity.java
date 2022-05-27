package br.com.onebyone.auto4doc.db.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import javax.persistence.*;
import java.io.Serializable;
import java.util.List;

@Data
@Entity
@Table(name = "empresas_estabelecimentos")
public class EmpresaEstabelecimentoEntity implements Serializable {

    @EmbeddedId
    private EmpresaEstabelecimentoId id;

    @OneToMany
    @JsonIgnore
    private List<NotaFiscalEntity> notas;
}
