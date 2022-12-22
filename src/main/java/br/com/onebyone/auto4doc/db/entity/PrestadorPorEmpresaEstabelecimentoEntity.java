package br.com.onebyone.auto4doc.db.entity;

import br.com.onebyone.auto4doc.util.SheetColumnName;
import br.com.onebyone.auto4doc.util.SheetName;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;
import java.util.Base64;

@SheetName(name = "Prestadores")
@Entity
@Table(name = "emp_estab_prest_view")
public class PrestadorPorEmpresaEstabelecimentoEntity implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "id", insertable = false, updatable = false)
    private String id;

    @SheetColumnName(name = "Prestador")
    @Column(name = "prestador", insertable = false, updatable = false)
    private String prestador;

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

    public PrestadorPorEmpresaEstabelecimentoEntity() {
    }

    public PrestadorPorEmpresaEstabelecimentoEntity(String id, String prestador, String nome, boolean uploadBloqueado, String empresa, String estabelecimento) {
        this.id = id;
        this.prestador = prestador;
        this.nome = nome;
        this.uploadBloqueado = uploadBloqueado;
        this.empresa = empresa;
        this.estabelecimento = estabelecimento;
    }

    public String getId() {
        return new String(Base64.getDecoder().decode(id));
    }

    public String getPrestador() {
        return prestador;
    }

    public String getNome() {
        return nome;
    }

    public boolean isUploadBloqueado() {
        return uploadBloqueado;
    }

    public String getEmpresa() {
        return empresa;
    }

    public String getEstabelecimento() {
        return estabelecimento;
    }

    @Override
    public String toString() {
        return "PrestadorPorEmpresaEstabelecimentoEntity{" +
                "id='" + id + '\'' +
                ", prestador='" + prestador + '\'' +
                ", nome='" + nome + '\'' +
                ", uploadBloqueado=" + uploadBloqueado +
                ", empresa='" + empresa + '\'' +
                ", estabelecimento='" + estabelecimento + '\'' +
                '}';
    }
}
