package br.com.onebyone.auto4doc.db.entity;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import java.util.Objects;

@Getter
@Setter
@Entity
public class SumarioEntity {
        @Id
        @Column(insertable = false, updatable = false)
        private Integer id;

        @Column(insertable = false, updatable = false)
        private String empresa;

        @Column(insertable = false, updatable = false)
        private String estabelecimento;

        @Column(name = "estabelecimento_nome", insertable = false, updatable = false)
        private String estabelecimentoNome;

        @Column(insertable = false, updatable = false)
        private Integer qtd;

        @Column(name = "tot_vlr_servico", insertable = false, updatable = false)
        private Double totVlrServico;

        @Column(insertable = false, updatable = false)
        private String status;

        @Override
        public boolean equals(Object o) {
                if (this == o) return true;
                if (o == null || getClass() != o.getClass()) return false;
                SumarioEntity that = (SumarioEntity) o;
                return Objects.equals(id, that.id) && Objects.equals(empresa, that.empresa) && Objects.equals(estabelecimento, that.estabelecimento) && Objects.equals(estabelecimentoNome, that.estabelecimentoNome) && Objects.equals(qtd, that.qtd) && Objects.equals(totVlrServico, that.totVlrServico) && Objects.equals(status, that.status);
        }

        @Override
        public int hashCode() {
                return Objects.hash(id, empresa, estabelecimento, estabelecimentoNome, qtd, totVlrServico, status);
        }
}
