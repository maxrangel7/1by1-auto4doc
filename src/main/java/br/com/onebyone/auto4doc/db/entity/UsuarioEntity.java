package br.com.onebyone.auto4doc.db.entity;


import br.com.onebyone.auto4doc.model.transformation.SourceModel;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.ToString;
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
@EntityListeners(AuditingEntityListener.class)
@Entity
@Table(name = "usuario_tab")
public class UsuarioEntity implements UserDetails, SourceModel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @JsonProperty(required = true)
    private String email;

    @JsonProperty(required = true)
    private String nome;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String senha;

    private boolean ativo = true;

    private boolean notifica;

    @JsonProperty(required = true)
    private Integer perfil;

    private boolean externo;

    @Column(name = "empresa_usuario_externo")
    private String empresaUsuarioExterno;

    @Column(name = "termo_uso_aceito")
    private boolean termoUsoAceito;

    @Column(name = "dh_termo_uso_aceito")
    private LocalDate dhTermoUsoAceito;

    @Column(name = "criado_por")
    @CreatedBy
    private String createdBy;

    @Column(name = "criado_em")
    @Temporal(TemporalType.TIMESTAMP)
    @CreatedDate
    private Date createdDate;

    @Column(name = "modificado_por")
    @LastModifiedBy
    private String modifiedBy;

    @Column(name = "modificado_em")
    @Temporal(TemporalType.TIMESTAMP)
    @LastModifiedDate
    private Date modifiedDate;

    private boolean deletado;

    @Column(name = "primeiro_acesso")
    private boolean primeiroAcesso;

    @Column(name = "foto_url")
    private String fotoUrl;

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
        return permissao != null ? permissao : Set.of();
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
        if (o == null || getClass() != o.getClass()) return false;
        UsuarioEntity usuario = (UsuarioEntity) o;
        return ativo == usuario.ativo && notifica == usuario.notifica && externo == usuario.externo && termoUsoAceito == usuario.termoUsoAceito && deletado == usuario.deletado && primeiroAcesso == usuario.primeiroAcesso && Objects.equals(id, usuario.id) && Objects.equals(email, usuario.email) && Objects.equals(nome, usuario.nome) && Objects.equals(senha, usuario.senha) && Objects.equals(perfil, usuario.perfil) && Objects.equals(empresaUsuarioExterno, usuario.empresaUsuarioExterno) && Objects.equals(fotoUrl, usuario.fotoUrl) && Objects.equals(dhTermoUsoAceito, usuario.dhTermoUsoAceito) && Objects.equals(createdBy, usuario.createdBy) && Objects.equals(createdDate, usuario.createdDate) && Objects.equals(modifiedBy, usuario.modifiedBy) && Objects.equals(modifiedDate, usuario.modifiedDate) && Objects.equals(permissao, usuario.permissao) && Objects.equals(estabelecimentos, usuario.estabelecimentos);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, email, nome, senha, ativo, notifica, perfil, externo, empresaUsuarioExterno, termoUsoAceito, fotoUrl, dhTermoUsoAceito, createdBy, createdDate, modifiedBy, modifiedDate, deletado, primeiroAcesso, permissao, estabelecimentos);
    }
}
