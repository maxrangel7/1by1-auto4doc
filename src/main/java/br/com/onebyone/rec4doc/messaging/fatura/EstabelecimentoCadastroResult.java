package br.com.onebyone.rec4doc.messaging.fatura;

import br.com.onebyone.rec4doc.db.entity.EstabelecimentoEntity;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class EstabelecimentoCadastroResult {
    private final EstabelecimentoEntity estabelecimento;
    private final boolean criado;
}
