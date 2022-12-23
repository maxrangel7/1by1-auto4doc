package br.com.onebyone.auto4doc.db.entity;

import br.com.onebyone.auto4doc.db.model.UploadStatus;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Type;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import org.springframework.format.annotation.DateTimeFormat;

import javax.persistence.*;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

@Getter
@Setter
@ToString
@EntityListeners(AuditingEntityListener.class)
@Entity
@Table(name = "upload_tab")
public class UploadEntity {
    @Id
    @Type(type = "uuid-char")
    private UUID id = UUID.randomUUID();

    @Column(name = "nome_arquivo")
    private String nomeArquivo;

    @Column(name = "data_envio")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDateTime dataEnvio;

    @Column(name = "situacao")
    @Enumerated(EnumType.STRING)
    private UploadStatus situacao;

    @Column(name = "razao_social")
    private String razaoSocial;

    @OneToOne
    @JoinColumn(name = "cnpj_prestador", referencedColumnName = "cpf_cnpj")
    private PrestadorEntity prestador;

    @OneToOne
    @JoinColumn(name = "cnpj_tomador", referencedColumnName = "cpf_cnpj")
    private EstabelecimentoEntity tomador;

    @Column(name = "numero_nota")
    private String numeroNota;

    @Column(name = "serie_nota")
    private String serieNota;

    @Column(name = "data_emissao")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDateTime dataEmissao;

    @Column(name = "observacao")
    private String observacao;

    @Column(name = "protocolo")
    private String protocolo;

    @OneToOne
    @JoinColumn(name = "usuario_id", referencedColumnName = "id")
    private UsuarioEntity usuario;

    public UploadEntity() {
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UploadEntity that = (UploadEntity) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}