package br.com.onebyone.auto4doc.db.entity;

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
@Table(name = "USUARIO_EMP_VIEW")
public class EmpresaPorUsuarioEntity implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    private Integer id;
    @Column(name = "EMP_ID", insertable = false, updatable = false)
    private Integer empId;
    @Column(name = "EMP_NOME", insertable = false, updatable = false)
    private String empNome;
    @Column(name = "USU_ID", insertable = false, updatable = false)
    private Integer usuarioId;
}
