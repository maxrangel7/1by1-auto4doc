package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.TextractHandlerException;
import br.com.onebyone.auto4doc.messaging.dictionary.CommonDictionary;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class NFSeHandler {

    private static final String BREAK_LINE = "\n";

    public static Boolean handleInvoiceInformation(String content,
                                                   NFSeEntity nfse,
                                                   PrestadorEntity prestador,
                                                   EstabelecimentoEntity estabelecimento) throws TextractHandlerException {
        List<String> contentLines = Arrays.stream(content.split(BREAK_LINE)).collect(Collectors.toList());

        List<String> potentialContent = contentLines.stream().map(ConvertValues::normalizeString).filter(it -> it.startsWith("prefeitura")  || it.startsWith("municipio") || it.startsWith("danfse") || it.startsWith("pm")  || it.contains("prefeitura")).collect(Collectors.toList());

        for (String line : potentialContent) {
            // First - All character except alphabetic and white-space
            // Second - Remove white-space from the beginning
            line = line.replaceAll("[^\\p{Alpha} ]", "").replaceAll("^\\s+", "");
            for (String label : CommonDictionary.TOWN_HALL_LABEL) {
                if (line.contains(label)) {
                    String city;
                    if (label.equals("danfse")) {
                        city = "danfse";
                    } else {
                        if (label.equals("danfps-e")) {
                            city = "danfpse";
                        } else {
                            city = extractCity(line);
                            if (city == null) city = line.substring(label.length()).trim();
                        }
                    }

                    AvailableCities availableCity = AvailableCities.getCity(city);
                    if (availableCity == null) {
                        throw new TextractHandlerException("Leitor não habilitado para a prefeitura.");
                    }
                    return availableCity.getCityHandler().handle(contentLines, nfse, prestador, estabelecimento);
                }
            }
        }

        // Puxadinho factura Argentina
        List<String> potentialFacturas = contentLines.stream().map(ConvertValues::normalizeString).filter(it -> it.startsWith("ovniplast") || it.startsWith("ampacet")).collect(Collectors.toList());
        for (String lineFactura : potentialFacturas) {
            for (String label : CommonDictionary.FACTURAS_LABEL) {
                if (lineFactura.startsWith(label)) {
                    AvailableCities availableCity = AvailableCities.getCity(label);
                    if (availableCity == null) {
                        throw new TextractHandlerException("Diseño de factura no reconocido.");
                    }
                    return availableCity.getCityHandler().handle(contentLines, nfse, prestador, estabelecimento);
                }
            }
        }

        return false;
    }

    private static AvailableCities getFactura(List<String> contentLines) {
        List<String> potentialFacturas = contentLines.stream().map(ConvertValues::normalizeString).filter(it -> it.startsWith("ovniplast") || it.startsWith("ampacet")).collect(Collectors.toList());
        for (String lineFactura : potentialFacturas) {
            for (String label : CommonDictionary.FACTURAS_LABEL) {
                if (lineFactura.startsWith(label)) {
                    String city = lineFactura.substring(label.length()).trim();
                    AvailableCities availableCity = AvailableCities.getCity(city);
                    if (availableCity != null) return availableCity;
                }
            }
        }
        return null;
    }

    private static String extractCity(String text) {
        String[] patterns = {
                " de (.*?) - estado",
                " de (.*?)/",
                " de (.*?) secretaria",
                " de (.*?) -",
                " de (.*?) mg",
                " de (.*?) sp",
                " de (.*?) mt"
        };

        String result = null;
        for (String pattern : patterns) {
            Pattern p = Pattern.compile(pattern);
            Matcher m = p.matcher(text);
            if(m.find()) {
                result = m.group(1).replaceAll("\\s+$", "");
                break;
            }
        }
        return result;
    }
}
