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
@Table(name = "boleto_historico_tab")
public class BoletoHistoricoEntity implements Serializable, SourceModel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "boleto_id")
    private Long boletoId;

    private String historico;

    @Column(name = "beneficiario_origem")
    private String beneficiarioOrigem;

    @Column(name = "dh_historico")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime dhHistorico;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BoletoHistoricoEntity that = (BoletoHistoricoEntity) o;
        return Objects.equals(id, that.id) && Objects.equals(boletoId, that.boletoId) && Objects.equals(historico, that.historico) && Objects.equals(beneficiarioOrigem, that.beneficiarioOrigem) && Objects.equals(dhHistorico, that.dhHistorico);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, boletoId, historico, beneficiarioOrigem, dhHistorico);
    }
}