package br.com.onebyone.auto4doc.db.entity;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;

@Getter
@Setter
@Entity
@NamedNativeQueries({
        @NamedNativeQuery(
                name = "SumarioEntity.porEmpresa",
                query = "select row_number() OVER ()  AS id, count(*) as qtd_notas, sum(vlr_servico) as tot_vlr_servico\n" +
                        " from nfse_tab as nfse \n" +
                        " where nfse.tomador in (?)", resultClass = SumarioEntity.class
        ),
        @NamedNativeQuery(
                name = "SumarioEntity.porEstabelecimento",
                query = "select row_number() OVER ()  AS id, count(*) as qtd_notas, sum(vlr_servico) as tot_vlr_servico \n" +
                        "from nfse_tab as nfse \n" +
                        "where nfse.tomador = ? and dh_recepcao >= ? and dh_recepcao <= ?", resultClass = SumarioEntity.class)

})
public class SumarioEntity {
        @Id
        private Long id;
        private Double qtdNotas;
        private Double totVlrServico;
}
