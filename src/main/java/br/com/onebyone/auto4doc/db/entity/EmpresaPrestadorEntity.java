package br.com.onebyone.auto4doc.db.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import javax.persistence.*;
import java.io.Serializable;
import java.util.List;

@Data
@Entity
@Table(name = "empresas_prestadores")
public class EmpresaPrestadorEntity implements Serializable {

    @EmbeddedId
    private EmpresaPrestadorId id;

    @OneToMany
    @JsonIgnore
    private List<NotaFiscalEntity> notas;
}
