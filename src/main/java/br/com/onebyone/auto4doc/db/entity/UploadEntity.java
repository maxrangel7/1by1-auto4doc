package br.com.onebyone.auto4doc.db.entity;

import br.com.onebyone.auto4doc.db.model.UploadStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Type;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import org.springframework.format.annotation.DateTimeFormat;

import javax.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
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

    @Column(name = "numero_nota")
    private String numeroNota;

    @Column(name = "serie_nota")
    private String serieNota;

    @Column(name = "data_emissao")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate dataEmissao;

    @Column(name = "observacao")
    private String observacao;

    @Column(name = "protocolo")
    private String protocolo;

    @OneToOne
    @JoinColumn(name = "usuario_id", referencedColumnName = "id")
    private UsuarioEntity usuario;
}
