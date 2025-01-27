package br.com.onebyone.auto4doc.db.entity;


import br.com.onebyone.auto4doc.model.transformation.SourceModel;
import br.com.onebyone.auto4doc.util.SheetColumnName;
import br.com.onebyone.auto4doc.util.SheetName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.Hibernate;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import javax.persistence.*;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Date;
import java.util.Objects;
import java.util.Set;

@Getter
@Setter
@ToString
@RequiredArgsConstructor
@SheetName(name = "Usuários")
@EntityListeners(AuditingEntityListener.class)
@Entity
@Table(name = "usuario_tab")
public class UsuarioEntity implements UserDetails, SourceModel {
    @Id
    @SheetColumnName(name = "Id do Usuário")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @SheetColumnName(name = "Email")
    @JsonProperty(required = true)
    private String email;

    @SheetColumnName(name = "Nome")
    @JsonProperty(required = true)
    private String nome;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String senha;

    @SheetColumnName(name = "Está ativo?")
    private boolean ativo = true;

    @SheetColumnName(name = "Notifica por email?")
    private boolean notifica;

    @JsonProperty(required = true)
    private Integer perfil;

    @SheetColumnName(name = "Usuario externo")
    private boolean externo;

    @SheetColumnName(name = "Empresa do usuario externo")
    @Column(name = "empresa_usuario_externo")
    private String empresaUsuarioExterno;

    @SheetColumnName(name = "Termo de uso aceito")
    @Column(name = "termo_uso_aceito")
    private boolean termoUsoAceito;

    @SheetColumnName(name = "Data de aceite do termo de uso")
    @Column(name = "dh_termo_uso_aceito")
    private LocalDate dhTermoUsoAceito;

    @SheetColumnName(name = "Criado por")
    @Column(name = "criado_por")
    @CreatedBy
    private String createdBy;

    @SheetColumnName(name = "Data de criação", datePattern = "yyyy-MM-dd hh:mm:ss")
    @Column(name = "criado_em")
    @Temporal(TemporalType.TIMESTAMP)
    @CreatedDate
    private Date createdDate;

    @SheetColumnName(name = "Modificador por")
    @Column(name = "modificado_por")
    @LastModifiedBy
    private String modifiedBy;

    @SheetColumnName(name = "Modificado em", datePattern = "yyyy-MM-dd hh:mm:ss")
    @Column(name = "modificado_em")
    @Temporal(TemporalType.TIMESTAMP)
    @LastModifiedDate
    private Date modifiedDate;

    @SheetColumnName(name = "Está removido?")
    private boolean deletado;

    @Column(name = "primeiro_acesso")
    private boolean primeiroAcesso;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "USUARIO_PERMISSAO_TAB",
            joinColumns = { @JoinColumn(name = "USUARIO_ID") },
            inverseJoinColumns = { @JoinColumn(name = "PERMISSAO_ID") }
    )
    @ToString.Exclude
    private Set<PermissaoEntity> permissao;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "usu_emp_est_tab",
            joinColumns = { @JoinColumn(name = "USU_ID") },
            inverseJoinColumns = { @JoinColumn(name = "EST_ID") }
    )
    @ToString.Exclude
    private Set<EstabelecimentoEntity> estabelecimentos;

    @Override
    @JsonIgnore
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return getPermissao();
    }

    @Override
    @JsonIgnore
    public String getPassword() {
        return getSenha();
    }

    @Override
    public String getUsername() {
        return getEmail();
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return this.ativo;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        UsuarioEntity usuario = (UsuarioEntity) o;
        return id != null && Objects.equals(id, usuario.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
