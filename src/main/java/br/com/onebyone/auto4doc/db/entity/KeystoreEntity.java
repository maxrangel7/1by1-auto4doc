package br.com.onebyone.auto4doc.db.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import javax.persistence.*;
import javax.persistence.Entity;
import javax.persistence.Table;
import java.time.LocalDateTime;

@Getter
@Setter
@ToString
@RequiredArgsConstructor
@Entity
@Table(name = "keystore_tab")
public class KeystoreEntity {

    @Id
    @JsonProperty("id")
    @Column(name = "emp_id", length = 14, nullable = false)
    private String empresaId;

    @Column(name = "nome_arquivo", length = 45, nullable = false)
    private String nomeArquivo;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Column(name = "senha", length = 45, nullable = false)
    private String senha;

    @Column(name = "caminho", length = 45, nullable = false)
    private String caminho;

    @Column(name = "dias_aviso", nullable = false)
    private Integer diasAviso;

    @Column(name = "emails_notificacao")
    private String emailsNotificacao;

    @Column(name = "dh_ultima_atualizacao", nullable = false)
    private LocalDateTime dhUltimaAtualizacao;

    @Column(name = "dias_aviso", length = 45, nullable = false)
    private Integer diasAviso;

    @Column(name = "emails_notificacao", length = 300, nullable = false)
    private String emailsNotificacao;
}
