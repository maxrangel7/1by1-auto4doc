package br.com.onebyone.auto4doc.db.entity;

import br.com.onebyone.auto4doc.util.SheetColumnName;
import br.com.onebyone.auto4doc.util.SheetName;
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
                query = "select emp_id as empresa, tomador as estabelecimento, estab.nome, count(*) as qtd_notas, sum(vlr_servico) as tot_vlr_servico \n" +
                        "from nfse_tab as nfse, estabelecimento_tab estab\n" +
                        "where nfse.tomador = estab.cpf_cnpj and nfse.tomador in ?1 and dh_recepcao >= ?2 and dh_recepcao <= ?3\n" +
                        "group by tomador", resultClass = SumarioEntity.class
        ),
        @NamedNativeQuery(
                name = "SumarioEntity.porEstabelecimento",
                query = "select emp_id as empresa, tomador as estabelecimento, estab.nome, count(*) as qtd_notas, sum(vlr_servico) as tot_vlr_servico \n" +
                        "from nfse_tab as nfse, estabelecimento_tab estab\n" +
                        "where nfse.tomador = estab.cpf_cnpj and nfse.tomador = ? and dh_recepcao >= ? and dh_recepcao <= ?", resultClass = SumarioEntity.class),
        @NamedNativeQuery(
                name = "SumarioEntity.porPeriodo",
                query = "select emp_id as empresa, tomador as estabelecimento, estab.nome, count(*) as qtd_notas, sum(vlr_servico) as tot_vlr_servico \n" +
                        "from nfse_tab as nfse, estabelecimento_tab estab\n" +
                        "where nfse.tomador = estab.cpf_cnpj and dh_recepcao >= ? and dh_recepcao <= ?\n" +
                        "group by tomador", resultClass = SumarioEntity.class),
})
@SheetName(name = "Apuracao")
public class SumarioEntity {
        @SheetColumnName(name = "Empresa")
        private String empresa;
        @SheetColumnName(name = "Estabelecimento")
        @Id
        private String estabelecimento;
        @SheetColumnName(name = "Nome")
        private String nome;
        @SheetColumnName(name = "Quantidade de notas")
        private Integer qtdNotas;
        @SheetColumnName(name = "Valor total do serviço")
        private Double totVlrServico;

        @Override
        public boolean equals(Object o) {
                if (this == o) return true;
                if (o == null || getClass() != o.getClass()) return false;
                SumarioEntity that = (SumarioEntity) o;
                return Objects.equals(estabelecimento, that.estabelecimento);
        }

        @Override
        public int hashCode() {
                return Objects.hash(estabelecimento);
        }
}
