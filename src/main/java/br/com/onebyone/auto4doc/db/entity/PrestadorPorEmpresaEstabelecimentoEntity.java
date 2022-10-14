package br.com.onebyone.auto4doc.db.entity;

import br.com.onebyone.auto4doc.util.SheetColumnName;
import br.com.onebyone.auto4doc.util.SheetName;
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
@SheetName(name = "Prestadores")
@Entity
@Table(name = "emp_estab_prest_view")
public class PrestadorPorEmpresaEstabelecimentoEntity implements Serializable {
    private static final long serialVersionUID = 1L;

    @JsonIgnore
    @Id
    @Column(name = "rownum", insertable = false, updatable = false)
    private Integer rownum;

    @SheetColumnName(name = "CPF/CNPJ")
    @Column(name = "id", insertable = false, updatable = false)
    private String id;

    @SheetColumnName(name = "Nome/Razão Social")
    @Column(name = "nome", insertable = false, updatable = false)
    private String nome;

    @SheetColumnName(name = "Upload Bloqueado")
    @Column(name = "uploadbloqueado", insertable = false, updatable = false)
    private boolean uploadBloqueado;

    @Column(name = "empresa", insertable = false, updatable = false)
    private String empresa;

    @Column(name = "estabelecimento", insertable = false, updatable = false)
    private String estabelecimento;
}
