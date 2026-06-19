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
@Table(name = "nota_cobranca_historico_tab")
public class NotaCobrancaHistoricoEntity implements Serializable, SourceModel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nota_id")
    private Long notaId;

    private String historico;

    @Column(name = "fornecedor_origem")
    private String fornecedorOrigem;

    @Column(name = "fornecedor_origem_id")
    private Integer fornecedorOrigemId;

    @Column(name = "dh_historico")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime dhHistorico;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NotaCobrancaHistoricoEntity that = (NotaCobrancaHistoricoEntity) o;
        return Objects.equals(id, that.id)
                && Objects.equals(notaId, that.notaId)
                && Objects.equals(historico, that.historico)
                && Objects.equals(fornecedorOrigem, that.fornecedorOrigem)
                && Objects.equals(fornecedorOrigemId, that.fornecedorOrigemId)
                && Objects.equals(dhHistorico, that.dhHistorico);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, notaId, historico, fornecedorOrigem, fornecedorOrigemId, dhHistorico);
    }
}
