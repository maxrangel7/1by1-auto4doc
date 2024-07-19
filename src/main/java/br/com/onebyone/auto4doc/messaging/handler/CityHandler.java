package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.CommonDictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;

import java.util.List;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

public interface CityHandler {
    double THRESHOLD_COMPARISON = 0.80;
    boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento);

    void setCity(NFSeEntity nfse);
    default OrdemCompra getOrdemCompra(String text){
        OrdemCompra ordemCompra = null;

        String normalizeString = normalizeString(text);
        if (normalizeString.contains(CommonDictionary.ORDEM_COMPRA)) {
            ordemCompra = new OrdemCompra();

            int startIndexCompra = normalizeString.indexOf(CommonDictionary.ORDEM_COMPRA) + CommonDictionary.ORDEM_COMPRA.length();
            int endIndexCompra = normalizeString.indexOf(CommonDictionary.ORDEM_COMPRA_LINHA) - 1;
            String numeroOrdemCompra = endIndexCompra < 0 ? text.substring(startIndexCompra) : text.substring(startIndexCompra, endIndexCompra);

            ordemCompra.setNumero(numeroOrdemCompra.replaceAll("[^a-zA-Z0-9]", ""));

            if (normalizeString.contains(CommonDictionary.ORDEM_COMPRA_LINHA)) {
                int startIndexLinha = normalizeString.indexOf(CommonDictionary.ORDEM_COMPRA_LINHA) + CommonDictionary.ORDEM_COMPRA_LINHA.length();
                String resultLinha1 = text.substring(startIndexLinha);
                String resultLinha2 = resultLinha1.replaceAll("[^a-zA-Z0-9 ]", "");
                String resultLinha3 = resultLinha2.replaceAll("^\\s*", "");

                int endIndexLinha = resultLinha3.indexOf(" ");
                String linha = endIndexLinha < 0 ? resultLinha3 : resultLinha3.substring(0,endIndexLinha);
                ordemCompra.setLinha(linha.length() > 4 ? linha.substring(linha.length() - 4) : linha);
            }
        }
        return ordemCompra;
    }
}
