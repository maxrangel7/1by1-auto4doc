package br.com.onebyone.rec4doc.messaging.nfse.handler;

import br.com.onebyone.rec4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.rec4doc.db.entity.NFSeEntity;
import br.com.onebyone.rec4doc.db.entity.AgenteEntity;
import br.com.onebyone.rec4doc.messaging.model.OrdemCompra;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static br.com.onebyone.rec4doc.messaging.model.ConvertValues.normalizeString;

public interface CityHandler {
    double THRESHOLD_COMPARISON = 0.80;

    String[] PATTERN_ORDEM_COMPRA = {
            "ordem: (.*?) ",
            "ordem: (.*?)",
            "ordem: (.*?) fornecedor",
            "ordem compra n. (.*?) ",
            "ordem compra n. (.*?)$",
            "ordem compra n (.*?) ",
            "ordem compra n (.*?)$",
            "ordem compra: (.*?) ",
            "ordem compra: (.*?)$",
            "ordem compra: (.*?) -",
            "ordem compra: (.*?)-",
            "ordem compra: (.*?) r$",
            "ordem compra: (.*?) linha",
            "ordem compra:(.*?)$",
            "ordem compra:(.*?) ",
            "ordem compra\\s+(\\S+)",
            "ordem compra (.*?)$",
            "ordem compra (.*?) ",
            "ordem compra (.*?)",
            "ordem de compra n. (.*?) ",
            "ordem de compra n. (.*?)$",
            "ordem de compra n (.*?) ",
            "ordem de compra n (.*?)$",
            "ordem de compra numero (.*?)",
            "ordem de compra : (.*?)",
            "ordem de compra (.*?) ",
            "ordem de compra (.*?)$",
            "ordem de compra: po (.*?) ",
            "ordem de compra: (.*?) ",
            "ordem de compra: (.*?)$",
            "ordem de compra: (.*?) linha",
            "ordem de compra:(.*?) ",
            "ordem de compra:(.*?)$",
            "pedido de compra: (.*?). ",
            "pedido de compra: (.*?).",
            "pedido de compra: (.*?), ",
            "pedido de compra: (.*?),",
            "pedido de compra: (.*?) linha",
            "pedido de compra: (.*?)",
            "pedido de compras: (.*?),",
            "po: (.*?)",
            "oc:\\s*([a-z0-9]+)",
            "nossa ordem\\s*([a-z0-9]+)"
    };

    String[] PATTERN_ORDEM_COMPRA_LINHA = {
            "linha:\\s*(\\d+)",
            "linha: (.*?)",
            "linha: (.*?) ",
            "linha: (.*?)[,.;] ",
            "linha: (.*)",
            "linha: (.*)$",
            "linha:(.*?)[,.;] ",
            "linha:(.*?) ",
            "linha:(.*?)$",
            "linha\\s*(\\d+)",
            "linha (.*?)",
            "linha (.*?)[,.;] ",
            "linha (.*?)[,.;]",
            "linha (.*?)$",
            "linha (.*?) ",
    };

    boolean handle(List<String> content, NFSeEntity nfse, AgenteEntity prestador, EstabelecimentoEntity estabelecimento);

    void setCity(NFSeEntity nfse);

    default String getCnpj(String text) {
        String result = null;

        Pattern p = Pattern.compile(
                "((?<![0-9])(?:[0-9]{14}|[0-9]{2}[.,][0-9]{3}[.,][0-9]{3}/[0-9]{4}-?[0-9]{2}|[0-9]{2}[.,][0-9]{3}[.,][0-9]{3}/[0-9]{4} ?[0-9]{2})(?![0-9]))"
        );

        Matcher m = p.matcher(text);

        if (m.find()) {
            result = m.group(1).replaceAll("[^0-9]", "");
        }

        return result;
    }

    default String getCodigoServico(String text) {
        String result = null;

        //Pattern p = Pattern.compile("([0-9]{2}[.][0-9]{2}|[0-9][.][0-9]{2}|[0-9]{1,15})");
        Pattern p = Pattern.compile("([0-9][.][0-9]{2}|[0-9]{2}[.][0-9]{2}[.][0-9]{2}|[0-9]{2}[.][0-9]{2}|[0-9]{3,15})");
        Matcher m = p.matcher(text);
        if(m.find()) {
            result = m.group(1).replaceAll("\\s+","");
        }

        return result;
    }

    default OrdemCompra getOrdemCompra(String text){
        OrdemCompra ordemCompra = new OrdemCompra();

        String normalizedText = normalizeString(text);

        // Extract ordem compra
        for (String patternString : PATTERN_ORDEM_COMPRA) {
            Pattern p = Pattern.compile(patternString);
            Matcher m = p.matcher(normalizedText);
            if(m.find()) {
                String s = m.group(1);
                if (!s.isEmpty()) {
                   // ordemCompra.setNumero(s.replaceAll("\\s+","").replaceAll("\\D", ""));
                    ordemCompra.setNumero(s);
                    break;
                }
            }
        }

        // Extract ordem compra linha
        if (ordemCompra.getNumero() != null) {
            for (String patternString : PATTERN_ORDEM_COMPRA_LINHA) {
                Pattern p = Pattern.compile(patternString);
                Matcher m = p.matcher(normalizedText);
                if(m.find()) {
                    //result = m.group(1).replaceAll("\\s+","");
                    String linha = m.group(1).replaceAll("\\s+","").replaceAll("\\D", "");
                    if (linha.length() > 4) {
                        ordemCompra.setLinha(linha.substring(linha.length() - 4));
                    } else {
                        ordemCompra.setLinha(linha);
                    }
                    //ordemCompra.setLinha(m.group(1));
                    break;
                }
            }
        }

        return ordemCompra.getNumero() == null || ordemCompra.getNumero().isEmpty()? null : ordemCompra;
    }

    default String getCodigoVerificacao(String text, String pattern) {
        String result = null;

        Pattern p = Pattern.compile(pattern);

        if (p.matcher(text).matches()) {
            result = text;

        }
        return result;
    }

    default String getNumeroNota(String text, String pattern) {
        String result = null;

        Pattern p = Pattern.compile(pattern);

        if (p.matcher(text).matches()) {
            result = text;

        }
        return result;
    }

    default String getNumeroNota(String text) {
        return this.getNumeroNota(text, "^[0-9]([0-9\\/]{0,14}$)");
    }
}
