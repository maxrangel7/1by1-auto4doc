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
@Table(name = "USUARIO_ESTAB_VIEW")
public class EstabelecimentoPorUsuarioEntity implements Serializable {
    private static final long serialVersionUID = 1L;

    @JsonIgnore
    @Id
    private Integer id;

    @Column(insertable = false, updatable = false)
    private String emp_id;

    @Column(insertable = false, updatable = false)
    private String emp_nome;

    @Column(insertable = false, updatable = false)
    private String est_id;

    @Column(insertable = false, updatable = false)
    private String est_nome;

    @JsonProperty("usuario")
    @Column(name = "USU_ID", insertable = false, updatable = false)
    private Integer userId;
}
