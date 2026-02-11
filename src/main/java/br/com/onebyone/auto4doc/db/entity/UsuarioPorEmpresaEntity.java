package br.com.onebyone.auto4doc.db.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;

@Data
@Entity
@Table(name = "usuario_empresa_view")
public class UsuarioPorEmpresaEntity implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @JsonIgnore
    private long rownum;

    private String empresa;
    private String id;
    private String email;
    private String nome;
    private String perfil;
    private boolean ativo;
    private boolean notifica;
}
