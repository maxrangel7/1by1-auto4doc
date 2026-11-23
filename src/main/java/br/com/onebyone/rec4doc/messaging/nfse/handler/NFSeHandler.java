package br.com.onebyone.rec4doc.messaging.nfse.handler;

import br.com.onebyone.rec4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.rec4doc.db.entity.MunicipioEntity;
import br.com.onebyone.rec4doc.db.entity.NFSeEntity;
import br.com.onebyone.rec4doc.db.entity.AgenteEntity;
import br.com.onebyone.rec4doc.messaging.TextractHandlerException;
import br.com.onebyone.rec4doc.messaging.model.CommonDictionary;
import br.com.onebyone.rec4doc.messaging.model.ConvertValues;
import br.com.onebyone.rec4doc.service.MunicipioService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.LinkedHashMap;

import static java.util.stream.Collectors.toMap;
@Component
public class NFSeHandler {
    @Autowired
    private MunicipioService municipioService;
    private static MunicipioService staticMunicipioService;

    private static final Integer MAX_ATTEMPTS_CITY = 5;
    private static final String BREAK_LINE = "\n";

    @PostConstruct
    public void init() {
        staticMunicipioService = municipioService;
    }

    public static Boolean handleInvoiceInformation(String content,
                                                   NFSeEntity nfse,
                                                   AgenteEntity prestador,
                                                   EstabelecimentoEntity estabelecimento) throws TextractHandlerException {
        String[] linesAsArray = content.split(BREAK_LINE);
        Map<Integer, String> contentLines = IntStream
                .range(0, linesAsArray.length)
                .boxed()
                .collect(toMap(i -> i, i -> linesAsArray[i]));


        // Tax documents that are not service invoices
        Map<Integer, String> blacklist = contentLines
                .keySet()
                .stream()
                .filter(key -> {
                    String toFilter = ConvertValues.normalizeString(contentLines.get(key));
                    return toFilter.startsWith("dacte");
                })
                .collect(toMap(
                        Function.identity(),
                        index -> ConvertValues.normalizeString(contentLines.get(index)))
                );
        // Returns false if blacklist is not empty
        if (!blacklist.isEmpty()) return false;


        Map<Integer, String> potentialContent = contentLines
                .keySet()
                .stream()
                .filter(key -> {
                    String toFilter = ConvertValues.normalizeString(contentLines.get(key));
                    return toFilter.startsWith("prefeitura")
                            || toFilter.startsWith("turistica")
                            || toFilter.startsWith("pm")
                            || toFilter.startsWith("municipio da")
                            || toFilter.startsWith("municipio de")
                            || toFilter.startsWith("municipio do")
                            || toFilter.startsWith("municipio:")
                            || toFilter.startsWith("governo")
                            || toFilter.contains("prefeitura")
                            || toFilter.contains("giss.com.br")
                            || toFilter.contains("ginfes.com.br")
                            || toFilter.startsWith("danfese")
                            || toFilter.startsWith("danfse")
                            || toFilter.startsWith("danfps-e")
                            || toFilter.contains("ambiente gerador:");
                })
                .collect(toMap(
                        Function.identity(),                           // Mantém a chave original
                        index -> ConvertValues.normalizeString(contentLines.get(index)),  // Normaliza o valor
                        (e1, e2) -> e1,                               // Em caso de colisão de chave (não é comum aqui)
                        LinkedHashMap::new                            // Usa LinkedHashMap para preservar a ordem
                ));

        boolean isGiss = contentLines.values()
                .stream()
                .map(ConvertValues::normalizeString)
                .anyMatch(line ->
                        line.contains("giss.com.br")
                );

        boolean isGinfes = contentLines.values()
                .stream()
                .map(ConvertValues::normalizeString)
                .anyMatch(line ->
                        line.contains("ginfes.com.br")
                );

        if (isGiss) {
            boolean isGuarulhos = contentLines.values()
                    .stream()
                    .map(ConvertValues::normalizeString)
                    .anyMatch(line ->
                            line.contains("guarulhos.")
                    );
            if (isGuarulhos) {
                return AvailableCities.getCity("guarulhos")
                        .getCityHandler()
                        .handle(
                                Arrays.asList(linesAsArray),
                                nfse,
                                prestador,
                                estabelecimento
                        );
            }
        }

        if (isGinfes) {
            boolean isSantos = contentLines.values()
                    .stream()
                    .map(ConvertValues::normalizeString)
                    .anyMatch(line ->
                            line.contains("santos.")
                    );
            if (isSantos) {
                return AvailableCities.getCity("santos")
                        .getCityHandler()
                        .handle(
                                Arrays.asList(linesAsArray),
                                nfse,
                                prestador,
                                estabelecimento
                        );
            }
        }


        for (Map.Entry<Integer, String> set : potentialContent.entrySet()) {
            if (set.getValue().startsWith("ambiente gerador: 1") || set.getValue().startsWith("ambiente gerador: 2")) {
                return AvailableCities.getCity("danfse 2.0").getCityHandler().handle(Arrays.asList(linesAsArray), nfse, prestador, estabelecimento);
            }

            if (set.getValue().startsWith("danfese v2.0")) {
                return AvailableCities.getCity("danfese").getCityHandler().handle(Arrays.asList(linesAsArray), nfse, prestador, estabelecimento);
            }

//            if (set.getValue().startsWith("danfse v1")) {
//                return AvailableCities.getCity("danfse").getCityHandler().handle(Arrays.asList(linesAsArray), nfse, prestador, estabelecimento);
//            }

            if (set.getValue().startsWith("prefeitura de aparecida de goiania")) {
                return AvailableCities.getCity("aparecida de goiania").getCityHandler().handle(Arrays.asList(linesAsArray), nfse, prestador, estabelecimento);
            }
        }

        for (Integer key : potentialContent.keySet()) {
            // First - All character except alphabetic and white-space
            // Second - Remove white-space from the beginning
            String line = potentialContent.get(key);
            for (String label : CommonDictionary.TOWN_HALL_LABEL) {
                // if (line.contains(label)) {
                if (line.startsWith(label)) {
                    String city;
                    if (label.equals("danfps-e") || label.equals("danfpse")) {
                        city = "danfpse";
                    } else {
                        city = extractCity(line);
                        if (city == null || city.isEmpty()) {
                            city = line.substring(label.length()).trim();
                        }
                    }
                    AvailableCities availableCity = null;
                    MunicipioEntity municipio = null;

                    if (StringUtils.isBlank(city)) {
                        for (int i = 0; i < MAX_ATTEMPTS_CITY; i++) {
                            String normalizedString = ConvertValues.normalizeString(contentLines.get(key + i));
                            city = extractCity(normalizedString);
                            if (StringUtils.isBlank(city)) {
                                city = normalizedString;
                            }
                            availableCity = AvailableCities.getCity(city);

                            // availableCity = AvailableCities.getCity(ConvertValues.normalizeString(contentLines.get(key + i)));
                            if (availableCity != null) {
                                break;
                            }

                            municipio = staticMunicipioService.getNome(city);
                            if (municipio != null) break;
                        }
                    } else {
                        availableCity = AvailableCities.getCity(city);
                    }

                    if (availableCity == null) {
                        //if (town_hall_label_counter < town_hall_label_size) break;
                        municipio = staticMunicipioService.getNome(city);
                        if (municipio == null) break;

                        if (!StringUtils.isBlank(city)) {
                            throw new TextractHandlerException("Leitor não habilitado para a prefeitura: " + city);
                        }
                    } else {
                        return availableCity.getCityHandler().handle(Arrays.asList(linesAsArray), nfse, prestador, estabelecimento);
                    }
                }
            }
        }

        // Puxadinho factura Argentina
        // List<String> potentialFacturas = contentLines.values()
        //        .stream()
        //        .map(ConvertValues::normalizeString)
        //        .filter(it -> it.startsWith("ovniplast") || it.startsWith("ampacet")).toList());
        //for (String lineFactura : potentialFacturas) {
        //    for (String label : CommonDictionary.FACTURAS_LABEL) {
        //        if (lineFactura.startsWith(label)) {
        //            AvailableCities availableCity = AvailableCities.getCity(label);
        //            if (availableCity == null) {
        //                throw new TextractHandlerException("Diseño de factura no reconocido.");
        //            }
        //            return availableCity.getCityHandler().handle(Arrays.asList(linesAsArray), nfse, prestador, estabelecimento);
        //        }
        //    }
        //}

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
                "(.*?) v1.0",
                "municipio de (.*?) pr",
                "municipal de (.*?) rj",
                " de (.*?) - nota",
                " de (.*?) nota",
                " de (.*?) - estado",
                " de (.*?) estado de sao paulo",
                ": (.*?) /",
                " de (.*?)/",
                " de (.*?) - secretaria",
                " de (.*?) secretaria",
                " de (.*?) -",
                " de (.*?) mg",
                " de (.*?) sp",
                " de (.*?) mt",
                " de (.*?) go",
                " de (.*?)",
                ":(.*?) df",
                ": (.*?)/",
                ": (.*?) df",
                ": (.*?) - mt",
                ": (.*?) mt",
                ": (.*?) rs",
                "(.*?) / mt",
                "(.*?) - mt",
                "(.*?) /",
                "(.*?)/",
                " do (.*?)",
        };

        String result = null;
        for (String pattern : patterns) {
            Pattern p = Pattern.compile(pattern);
            Matcher m = p.matcher(text);
            if (m.find()) {
                result = m.group(1).replaceAll("\\s+$", "");
                break;
            }
        }
        return result;
    }
}
