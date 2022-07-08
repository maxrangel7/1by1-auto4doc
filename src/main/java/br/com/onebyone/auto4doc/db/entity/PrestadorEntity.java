package br.com.onebyone.auto4doc.db.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import javax.persistence.*;
import java.io.Serializable;
import java.util.List;

@Data
@Entity
@Table(name = "prestadores_tab")
public class PrestadorEntity implements Serializable {
    @Id
    @Column(name = "cnpjcpf_prest")
    private String cnpjCpfPrest;

    @Column(name = "nome")
    private String nome;

    @OneToMany
    @JsonIgnore
    private List<NotaFiscalEntity> notas;
}
