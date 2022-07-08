package br.com.onebyone.auto4doc.db.entity;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;

@Data
@Entity
@Table(name = "empresas_tab")
public class EmpresaEntity {

    @Id
    @Column(name = "cnpjcpf_emp")
    private String cnpjCpfEmp;

    @Column(name = "nome")
    private String nome;

    /*@OneToMany
    @JsonIgnore
    private List<EstabelecimentoEntity> estabelecimentos;

    @OneToMany
    @JsonIgnore
    private List<NotaFiscalEntity> notas;

    @OneToMany
    @JsonIgnore
    private List<PrestadorEntity> prestadores;

    /*@OneToMany
    @JsonIgnore
    private List<Usuario> usuarios;*/


}
