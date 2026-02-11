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
@Table(name = "nfse_historico_tab")
public class NFSeHistoricoEntity implements Serializable, SourceModel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nfse_id")
    private Long nfseId;

    private String historico;

    @Column(name = "executante_origem")
    private String executanteOrigem;

    @Column(name = "dh_historico")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime dhHistorico;

    @Column(name = "caminho_pdf")
    private String caminhoPDF;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NFSeHistoricoEntity that = (NFSeHistoricoEntity) o;
        return Objects.equals(id, that.id) && Objects.equals(nfseId, that.nfseId) && Objects.equals(historico, that.historico) && Objects.equals(executanteOrigem, that.executanteOrigem) && Objects.equals(dhHistorico, that.dhHistorico) && Objects.equals(caminhoPDF, that.caminhoPDF);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, nfseId, historico, executanteOrigem, dhHistorico, caminhoPDF);
    }
}