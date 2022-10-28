package br.com.onebyone.auto4doc.db.entity;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;
import java.util.Objects;

@Getter
@Setter
@Entity
@NamedNativeQueries({
        @NamedNativeQuery(
                name = "SumarioEntity.porEmpresa",
                query = "select row_number() OVER ()  AS id, emp_id as empresa, tomador as estabelecimento, estab.nome, count(*) as qtd_notas, sum(vlr_servico) as tot_vlr_servico \n" +
                        "from nfse_tab as nfse, estabelecimento_tab estab\n" +
                        "where nfse.tomador = estab.cpf_cnpj and nfse.tomador in ?1 and dh_recepcao >= ?2 and dh_recepcao <= ?3\n" +
                        "group by tomador;", resultClass = SumarioEntity.class
        ),
        @NamedNativeQuery(
                name = "SumarioEntity.porEstabelecimento",
                query = "select row_number() OVER ()  AS id, emp_id as empresa, tomador as estabelecimento, estab.nome, count(*) as qtd_notas, sum(vlr_servico) as tot_vlr_servico \n" +
                        "from nfse_tab as nfse, estabelecimento_tab estab\n" +
                        "where nfse.tomador = estab.cpf_cnpj and nfse.tomador = ? and dh_recepcao >= ? and dh_recepcao <= ?", resultClass = SumarioEntity.class),
        @NamedNativeQuery(
                name = "SumarioEntity.porPeriodo",
                query = "select row_number() OVER ()  AS id, emp_id as empresa, tomador as estabelecimento, estab.nome, count(*) as qtd_notas, sum(vlr_servico) as tot_vlr_servico \n" +
                        "from nfse_tab as nfse, estabelecimento_tab estab\n" +
                        "where nfse.tomador = estab.cpf_cnpj and dh_recepcao >= ? and dh_recepcao <= ?\n" +
                        "group by tomador", resultClass = SumarioEntity.class),
})
public class SumarioEntity {
        @Id
        private Long id;
        private String empresa;
        private String estabelecimento;
        private String nome;
        private Integer qtdNotas;
        private Double totVlrServico;

        @Override
        public boolean equals(Object o) {
                if (this == o) return true;
                if (o == null || getClass() != o.getClass()) return false;
                SumarioEntity that = (SumarioEntity) o;
                return Objects.equals(id, that.id);
        }

        @Override
        public int hashCode() {
                return Objects.hash(id);
        }

        @Override
        public String toString() {
                return "SumarioEntity{" +
                        "id=" + id +
                        ", empresa='" + empresa + '\'' +
                        ", estabelecimento='" + estabelecimento + '\'' +
                        ", nome='" + nome + '\'' +
                        ", qtdNotas=" + qtdNotas +
                        ", totVlrServico=" + totVlrServico +
                        '}';
        }
}
