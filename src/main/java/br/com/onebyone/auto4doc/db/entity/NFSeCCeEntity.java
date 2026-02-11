package br.com.onebyone.auto4doc.db.entity;

import br.com.onebyone.auto4doc.model.transformation.SourceModel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import javax.persistence.*;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;

@Getter
@Setter
@RequiredArgsConstructor
@Entity
@IdClass(NFSeCCeId.class)
@Table(name = "nfse_carta_correcao_tab")
public class NFSeCCeEntity implements Serializable, SourceModel {
    @Id
    @Column(name = "nfse_id")
    private Long nfseId;

    @Id
    private Integer sequencia;

    @Column(name = "dh_correcao")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime dhCorrecao;

    @Column(name = "dh_recepcao")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime dhRecepcao;

    @Column(name = "caminho_pdf")
    private String caminhoPDF;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NFSeCCeEntity that = (NFSeCCeEntity) o;
        return Objects.equals(nfseId, that.nfseId) && Objects.equals(sequencia, that.sequencia) && Objects.equals(dhCorrecao, that.dhCorrecao) && Objects.equals(dhRecepcao, that.dhRecepcao) && Objects.equals(caminhoPDF, that.caminhoPDF);
    }

    @Override
    public int hashCode() {
        return Objects.hash(nfseId, sequencia, dhCorrecao, dhRecepcao, caminhoPDF);
    }
}