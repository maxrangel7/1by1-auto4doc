package br.com.onebyone.auto4doc.db.model;

import javax.persistence.Column;
import javax.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class UsuarioPermissaoId implements Serializable {
    @Column(name = "usuario_id")
    Integer usuarioId;
    @Column(name = "permissao_id")
    Integer permissaoId;

    public UsuarioPermissaoId() {
    }

    public UsuarioPermissaoId(Integer usuarioId, Integer permissaoId) {
        this.usuarioId = usuarioId;
        this.permissaoId = permissaoId;
    }

    public Integer getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(Integer usuarioId) {
        this.usuarioId = usuarioId;
    }

    public Integer getPermissaoId() {
        return permissaoId;
    }

    public void setPermissaoId(Integer permissaoId) {
        this.permissaoId = permissaoId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UsuarioPermissaoId that = (UsuarioPermissaoId) o;
        return Objects.equals(usuarioId, that.usuarioId) && Objects.equals(permissaoId, that.permissaoId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(usuarioId, permissaoId);
    }
}
