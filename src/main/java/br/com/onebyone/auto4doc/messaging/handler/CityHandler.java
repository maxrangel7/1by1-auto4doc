package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.CommonDictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

public interface CityHandler {
    double THRESHOLD_COMPARISON = 0.80;

    boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento);

    void setCity(NFSeEntity nfse);

    default  String getCnpj(String text) {
        String result = null;

        Pattern p = Pattern.compile("([0-9]{2}[\\\\.][0-9]{3}[\\\\.][0-9]{3}[\\\\/][0-9]{4}-?[0-9]{2})");
        Matcher m = p.matcher(text);
        if(m.find()) {
            result = m.group(1).replaceAll("\\s+","");
        }

        return result;
    }

    default  String getCodigoServico(String text) {
        String result = null;

        Pattern p = Pattern.compile("([0-9]{2}[\\\\.][0-9]{2}|[0-9]{1}[\\\\.][0-9]{2})");
        Matcher m = p.matcher(text);
        if(m.find()) {
            result = m.group(1).replaceAll("\\s+","");
        }

        return result;
    }

    default OrdemCompra getOrdemCompra(String text){
        OrdemCompra ordemCompra = null;

        String normalizedText = normalizeString(text);
        if (normalizedText.contains(CommonDictionary.ORDEM_COMPRA)) {
            ordemCompra = new OrdemCompra();

            // text from the purchase order
            String textFromOrdemCompra = text.substring(normalizedText.indexOf(CommonDictionary.ORDEM_COMPRA));
            String normalizedTextFromOrdemCompra = normalizeString(textFromOrdemCompra);
          
            int startIndexCompra = normalizedTextFromOrdemCompra.indexOf(CommonDictionary.ORDEM_COMPRA) + CommonDictionary.ORDEM_COMPRA.length();
            int endIndexCompra = normalizedTextFromOrdemCompra.indexOf(CommonDictionary.ORDEM_COMPRA_LINHA) - 1;

            String numeroOrdemCompra = endIndexCompra < 0 ? textFromOrdemCompra.substring(startIndexCompra) : textFromOrdemCompra.substring(startIndexCompra, endIndexCompra);

            ordemCompra.setNumero(numeroOrdemCompra.replaceAll("[^a-zA-Z0-9]", ""));

            if (normalizedTextFromOrdemCompra.contains(CommonDictionary.ORDEM_COMPRA_LINHA)) {
                String linha = getlinha(normalizedTextFromOrdemCompra, textFromOrdemCompra);
                ordemCompra.setLinha(linha.length() > 4 ? linha.substring(linha.length() - 4) : linha);
            }
        }
        return ordemCompra;
    }

    private static String getlinha(String normalizedTextFromOrdemCompra, String textFromOrdemCompra) {
        int startIndexLinha = normalizedTextFromOrdemCompra.indexOf(CommonDictionary.ORDEM_COMPRA_LINHA) + CommonDictionary.ORDEM_COMPRA_LINHA.length();
        String resultLinha1 = textFromOrdemCompra.substring(startIndexLinha);
        String resultLinha2 = resultLinha1.replaceAll("[^a-zA-Z0-9 ]", "");
        String resultLinha3 = resultLinha2.replaceAll("^\\s*", "");

        int endIndexLinha = resultLinha3.indexOf(" ");

        return endIndexLinha < 0 ? resultLinha3 : resultLinha3.substring(0,endIndexLinha);
    }
}
