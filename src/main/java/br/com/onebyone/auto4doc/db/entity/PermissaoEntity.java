package br.com.onebyone.auto4doc.db.entity;

import lombok.Data;
import org.springframework.security.core.GrantedAuthority;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;

@Data
@Entity
@Table(name = "PERMISSAO_TAB")
public class Permissao implements GrantedAuthority {
    @Id
    private Long id;
    private String descricao;

    @Override
    public String getAuthority() {
        return descricao;
    }
}
