package br.com.onebyone.auto4doc.db.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;

@Getter
@Setter
@ToString
@RequiredArgsConstructor
@Entity
@Table(name = "usuario_estab_view")
public class EstabelecimentoPorUsuarioEntity implements Serializable {
    private static final long serialVersionUID = 1L;

    @JsonIgnore
    @Id
    @Column(name = "ID",insertable = false, updatable = false)
    private Integer idRegistro;

    @JsonIgnore
    @Column(name = "EMP_ID",insertable = false, updatable = false)
    private String empId;

    @JsonIgnore
    @Column(name = "EMP_NOME",insertable = false, updatable = false)
    private String empNome;

    @Column(name = "EST_ID",insertable = false, updatable = false)
    private String id;

    @Column(name = "EST_NOME",insertable = false, updatable = false)
    private String nome;

    @Column(name = "EST_DIA",insertable = false, updatable = false)
    private String dia;

    @Column(name = "EST_HORA",insertable = false, updatable = false)
    private String hora;

    @JsonIgnore
    @Column(name = "USU_ID", insertable = false, updatable = false)
    private Integer userId;
}
