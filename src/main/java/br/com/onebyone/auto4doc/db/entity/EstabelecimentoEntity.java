package br.com.onebyone.auto4doc.db.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import javax.persistence.*;
import java.io.Serializable;
import java.util.List;

@Data
@Entity
@Table(name = "estabelecimentos_tab")
public class EstabelecimentoEntity implements Serializable {
    @Id
    @Column(name = "cnpjcpf_est")
    private String cnpjCpfEst;

    private String nome;

    @OneToMany
    @JsonIgnore
    private List<NotaFiscalEntity> notas;

}
