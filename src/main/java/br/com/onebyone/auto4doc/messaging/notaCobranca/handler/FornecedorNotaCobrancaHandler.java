package br.com.onebyone.auto4doc.messaging.notaCobranca.handler;

import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.NotaCobrancaEntity;
import br.com.onebyone.auto4doc.db.entity.NotaCobrancaItemEntity;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public interface FornecedorNotaCobrancaHandler {
    double THRESHOLD_COMPARISON = 0.80;

    boolean handle(List<String> content,
                   NotaCobrancaEntity nota,
                   List<NotaCobrancaItemEntity> itens,
                   AgenteEntity fornecedor,
                   EstabelecimentoEntity estabelecimento);

    default String getCnpj(String text) {
        Pattern p = Pattern.compile("([0-9]{2}[.,][0-9]{3}[.,][0-9]{3}/[0-9]{4}-?[0-9]{2}|[0-9]{14}|[0-9]{2}[.,][0-9]{3}[.,][0-9]{3}/[0-9]{4} ?[0-9]{2})");
        Matcher m = p.matcher(text);
        if (m.find()) {
            return m.group(1).replaceAll("[^0-9]", "");
        }
        return null;
    }
}
