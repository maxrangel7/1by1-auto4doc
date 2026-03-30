//package br.com.onebyone.auto4doc.messaging.handlerBoletos;
//
//import br.com.onebyone.auto4doc.db.entity.*;
//import br.com.onebyone.auto4doc.messaging.TextractHandlerException;
//import br.com.onebyone.auto4doc.messaging.dictionary.CommonDictionary;
//import br.com.onebyone.auto4doc.messaging.handler.ConvertValues;
//import br.com.onebyone.auto4doc.service.MunicipioService;
//import org.apache.commons.lang3.StringUtils;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.stereotype.Component;
//
//import javax.annotation.PostConstruct;
//import java.util.Arrays;
//import java.util.List;
//import java.util.Map;
//import java.util.function.Function;
//import java.util.regex.Matcher;
//import java.util.regex.Pattern;
//import java.util.stream.Collectors;
//import java.util.stream.IntStream;
//import java.util.LinkedHashMap;
//
//import static java.util.stream.Collectors.toMap;
//@Component
//public class BoletoHandler {
//    @Autowired
//    private MunicipioService municipioService;
//    private static MunicipioService staticMunicipioService;
//
//    private static final Integer MAX_ATTEMPTS_CITY = 5;
//    private static final String BREAK_LINE = "\n";
//
//    @PostConstruct
//    public void init() {
//        staticMunicipioService = municipioService;
//    }
//
//    public static Boolean handleBoletoInformation(String content,
//                                                   BoletoEntity boleto,
//                                                   PrestadorEntity prestador,
//                                                   EstabelecimentoEntity estabelecimento) throws TextractHandlerException {
//        String[] linesAsArray = content.split(BREAK_LINE);
//        Map<Integer, String> contentLines = IntStream
//                .range(0, linesAsArray.length)
//                .boxed()
//                .collect(toMap(i -> i, i -> linesAsArray[i]));
//
//
//        Map<Integer, String> potentialContent = contentLines
//                .keySet()
//                .stream()
//                .filter(key -> {
//                    String toFilter = ConvertValues.normalizeString(contentLines.get(key));
//                    return toFilter.startsWith("banco")
//                            || toFilter.startsWith("nubank")
//                            || toFilter.startsWith("btg")
//                            || toFilter.startsWith("safra")
//                            || toFilter.startsWith("c6")
//                            || toFilter.startsWith("pagbank")
//                            || toFilter.startsWith("mercado")
//                            || toFilter.startsWith("caixa")
//                            || toFilter.startsWith("inter")
//                            || toFilter.startsWith("picpay")
//                            || toFilter.startsWith("santander")
//                            || toFilter.startsWith("next")
//                            || toFilter.startsWith("bradesco")
//                            || toFilter.startsWith("itau");
//                })
//                .collect(toMap(
//                        Function.identity(),                           // Mantém a chave original
//                        index -> ConvertValues.normalizeString(contentLines.get(index)),  // Normaliza o valor
//                        (e1, e2) -> e1,                               // Em caso de colisão de chave (não é comum aqui)
//                        LinkedHashMap::new                            // Usa LinkedHashMap para preservar a ordem
//                ));
//
//
//        for (Integer key : potentialContent.keySet()) {
//            // First - All character except alphabetic and white-space
//            // Second - Remove white-space from the beginning
//            String line = potentialContent.get(key);
//            ///line = line.replaceAll("[^\\p{Alpha} ]", "").replaceAll("^\\s+", "");
//            for (String label : CommonDictionary.BANCO_LABEL) {
//                // if (line.contains(label)) {
//                if (line.startsWith(label)) {
//                    String bank;
//                    AvailableBanks availableBank = null;
//
//                    if (StringUtils.isBlank(bank)) {
//                        for (int i = 0; i < MAX_ATTEMPTS_CITY; i++) {
//                            String normalizedString = ConvertValues.normalizeString(contentLines.get(key + i));
//                            city = extractCity(normalizedString);
//                            if (StringUtils.isBlank(city)) {
//                                city = normalizedString;
//                            }
//                            availableCity = AvailableCities.getCity(city);
//
//                            // availableCity = AvailableCities.getCity(ConvertValues.normalizeString(contentLines.get(key + i)));
//                            if (availableCity != null) {
//                                break;
//                            }
//
//                            municipio = staticMunicipioService.getNome(city);
//                            if (municipio != null) break;
//                        }
//                    } else {
//                        availableCity = AvailableCities.getCity(city);
//                    }
//
//                    if (availableCity == null) {
//                        //if (town_hall_label_counter < town_hall_label_size) break;
//                        municipio = staticMunicipioService.getNome(city);
//                        if (municipio == null) break;
//
//                        if (!StringUtils.isBlank(city)) {
//                            throw new TextractHandlerException("Leitor não habilitado para a prefeitura: " + city);
//                        }
//                    } else {
//                        return availableCity.getCityHandler().handle(Arrays.asList(linesAsArray), nfse, prestador, estabelecimento);
//                    }
//                }
//            }
//        }
//
//        // Puxadinho factura Argentina
//        // List<String> potentialFacturas = contentLines.values()
//        //        .stream()
//        //        .map(ConvertValues::normalizeString)
//        //        .filter(it -> it.startsWith("ovniplast") || it.startsWith("ampacet")).toList());
//        //for (String lineFactura : potentialFacturas) {
//        //    for (String label : CommonDictionary.FACTURAS_LABEL) {
//        //        if (lineFactura.startsWith(label)) {
//        //            AvailableCities availableCity = AvailableCities.getCity(label);
//        //            if (availableCity == null) {
//        //                throw new TextractHandlerException("Diseño de factura no reconocido.");
//        //            }
//        //            return availableCity.getCityHandler().handle(Arrays.asList(linesAsArray), nfse, prestador, estabelecimento);
//        //        }
//        //    }
//        //}
//
//        return false;
//    }
//
//    private static String extractCity(String text) {
//        String[] patterns = {
//                "(.*?) v1.0",
//                "municipal de (.*?) rj",
//                " de (.*?) - nota",
//                " de (.*?) nota",
//                " de (.*?) - estado",
//                " de (.*?) estado de sao paulo",
//                " de (.*?)/",
//                " de (.*?) - secretaria",
//                " de (.*?) secretaria",
//                " de (.*?) -",
//                " de (.*?) mg",
//                " de (.*?) sp",
//                " de (.*?) mt",
//                " de (.*?) go",
//                "(.*?) / mt",
//                "(.*?) /",
//                " de (.*?)",
//                " do (.*?)",
//        };
//
//        String result = null;
//        for (String pattern : patterns) {
//            Pattern p = Pattern.compile(pattern);
//            Matcher m = p.matcher(text);
//            if (m.find()) {
//                result = m.group(1).replaceAll("\\s+$", "");
//                break;
//            }
//        }
//        return result;
//    }
//}
