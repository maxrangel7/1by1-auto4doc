package br.com.onebyone.auto4doc.db.entity;

import lombok.*;
import org.hibernate.Hibernate;
import org.springframework.security.core.GrantedAuthority;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.util.Objects;

@Getter
@Setter
@ToString
@RequiredArgsConstructor
@Entity
@Table(name = "permissao_tab")
public class PermissaoEntity implements GrantedAuthority {
    @Id
    private Long id;
    private String descricao;

    @Override
    public String getAuthority() {
        return descricao;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        PermissaoEntity permissao = (PermissaoEntity) o;
        return id != null && Objects.equals(id, permissao.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
