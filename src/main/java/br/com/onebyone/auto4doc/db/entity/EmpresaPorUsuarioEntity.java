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
@Table(name = "usuario_emp_view")
public class EmpresaPorUsuarioEntity implements Serializable {
    private static final long serialVersionUID = 1L;

    @JsonIgnore
    @Id
    private Integer id;

    @JsonProperty("id")
    @Column(name = "EMP_ID",insertable = false, updatable = false)
    private String empId;

    @JsonProperty("nome")
    @Column(name = "EMP_NOME",insertable = false, updatable = false)
    private String empNome;

    @JsonProperty("user")
    @Column(name = "USU_ID", insertable = false, updatable = false)
    private Integer userId;
}
