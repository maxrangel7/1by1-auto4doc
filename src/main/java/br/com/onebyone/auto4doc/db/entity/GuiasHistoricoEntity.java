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
@Table(name = "guias_historico_tab")
public class GuiasHistoricoEntity implements Serializable, SourceModel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "guias_id")
    private Long guiasId;

    private String historico;

    @Column(name = "arrecadador_origem")
    private String arrecadadorOrigem;

    @Column(name = "dh_historico")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime dhHistorico;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        GuiasHistoricoEntity that = (GuiasHistoricoEntity) o;
        return Objects.equals(id, that.id) && Objects.equals(guiasId, that.guiasId) && Objects.equals(historico, that.historico) && Objects.equals(arrecadadorOrigem, that.arrecadadorOrigem) && Objects.equals(dhHistorico, that.dhHistorico);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, guiasId, historico, arrecadadorOrigem, dhHistorico);
    }
}