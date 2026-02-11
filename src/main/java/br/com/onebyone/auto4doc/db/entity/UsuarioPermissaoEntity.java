package br.com.onebyone.auto4doc.db.entity;

import br.com.onebyone.auto4doc.db.model.UsuarioPermissaoId;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import javax.persistence.EmbeddedId;
import javax.persistence.Entity;
import javax.persistence.Table;

@Getter
@Setter
@ToString
@RequiredArgsConstructor
@Entity
@Table(name = "usuario_permissao_tab")
public class UsuarioPermissaoEntity {
    @EmbeddedId
    UsuarioPermissaoId usuarioPermissaoId;

    public UsuarioPermissaoEntity(UsuarioPermissaoId usuarioPermissaoId) {
        this.usuarioPermissaoId = usuarioPermissaoId;
    }
}
