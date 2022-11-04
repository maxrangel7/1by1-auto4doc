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
