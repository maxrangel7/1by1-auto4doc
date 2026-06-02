package br.com.onebyone.auto4doc.messaging.notaDebito.handler;

import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.db.entity.NotaDebitoEntity;
import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public interface SupplierHandler {
    double THRESHOLD_COMPARISON = 0.80;

    boolean handle(List<String> content, NotaDebitoEntity notaDebito, AgenteEntity fornecedor, EstabelecimentoEntity estabelecimento);

    default String getCnpj(String text) {
        String result = null;

        Pattern p = Pattern.compile("([0-9]{2}[.,][0-9]{3}[.,][0-9]{3}/[0-9]{4}-?[0-9]{2}|[0-9]{14}|[0-9]{2}[.,][0-9]{3}[.,][0-9]{3}/[0-9]{4} ?[0-9]{2})");
        Matcher m = p.matcher(text);
        if(m.find()) {
            result = m.group(1).replaceAll("[^0-9]", "");
        }

        return result;
    }
}
