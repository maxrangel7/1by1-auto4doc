package br.com.onebyone.auto4doc.db.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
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
    private Integer id;

    @JsonIgnore
    @Column(name = "EMP_ID",insertable = false, updatable = false)
    private String empId;

    @JsonIgnore
    @Column(name = "EMP_NOME",insertable = false, updatable = false)
    private String empNome;

    @JsonProperty("id")
    @Column(name = "EST_ID",insertable = false, updatable = false)
    private String estId;

    @JsonProperty("nome")
    @Column(name = "EST_NOME",insertable = false, updatable = false)
    private String estNome;

    @JsonProperty("dia")
    @Column(name = "EST_DIA",insertable = false, updatable = false)
    private String estDia;

    @JsonProperty("hora")
    @Column(name = "EST_HORA",insertable = false, updatable = false)
    private String estHora;

    @JsonProperty("user")
    @Column(name = "USU_ID", insertable = false, updatable = false)
    private Integer userId;
}
