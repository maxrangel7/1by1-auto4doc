package br.com.onebyone.auto4doc.messaging.handler.guias;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.GuiasEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.TextractHandlerException;
import br.com.onebyone.auto4doc.messaging.dictionary.CommonDictionary;
import br.com.onebyone.auto4doc.messaging.handler.ConvertValues;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import java.util.LinkedHashMap;

import static java.util.stream.Collectors.toMap;
@Component
public class GuiasHandler {

    private static final Integer MAX_ATTEMPTS_ENTITIES = 5;
    private static final String BREAK_LINE = "\n";

    public static Boolean handleGuiaInformation(String content,
                                                   GuiasEntity guia,
                                                   AgenteEntity arrecadador,
                                                   EstabelecimentoEntity estabelecimento) throws TextractHandlerException {
        if (StringUtils.isBlank(content)) {
            return false;
        }

        String[] linesAsArray = content.split(BREAK_LINE);
        List<String> lines = Arrays.asList(linesAsArray);

        Map<Integer, String> contentLines = IntStream
                .range(0, linesAsArray.length)
                .boxed()
                .collect(toMap(i -> i, i -> linesAsArray[i]));


        Map<Integer, String> potentialContent = contentLines
                .keySet()
                .stream()
                .filter(key -> {
                    String toFilter = ConvertValues.normalizeString(contentLines.get(key));
                    return toFilter.contains("prefeitura")
                            || toFilter.contains("municipio")
                            || toFilter.contains("governo")
                            || toFilter.contains("secretaria da fazenda")
                            || toFilter.contains("guia de recolhimento")
                            || toFilter.contains("divida ativa")
                            || toFilter.contains("issqn e taxas")
                            || toFilter.contains("arrecadacao");
                })
                .collect(toMap(
                        Function.identity(),                           // Mantém a chave original
                        index -> ConvertValues.normalizeString(contentLines.get(index)),  // Normaliza o valor
                        (e1, e2) -> e1,                               // Em caso de colisão de chave (não é comum aqui)
                        LinkedHashMap::new                            // Usa LinkedHashMap para preservar a ordem
                ));

        String entity = null;
        String imposto = null;

        AvailableEntities availableEntities = null;

        for (Integer key : potentialContent.keySet()) {

            String line = potentialContent.get(key);

            if (StringUtils.isBlank(line)) {
                continue;
            }

            for (int i = 0;
                 i < MAX_ATTEMPTS_ENTITIES;
                 i++) {

                int currentIndex = key + i;

                if (!contentLines.containsKey(currentIndex)) {
                    break;
                }

                String currentLine =
                        contentLines.get(currentIndex);

                if (currentLine == null) {
                    continue;
                }

                String normalizedString =
                        ConvertValues.normalizeString(currentLine);

                // tenta descobrir entidade
                String extractedEntity =
                        extractEntity(normalizedString);

                if (!StringUtils.isBlank(extractedEntity)) {
                    entity = extractedEntity;
                }

                // fallback simples
                if (StringUtils.isBlank(entity)) {

                    for (String currentLabel : CommonDictionary.GUIAS_LABEL) {

                        String normalizedLabel =
                                ConvertValues.normalizeString(currentLabel);

                        if (normalizedString.contains(normalizedLabel)) {

                            int index =
                                    normalizedString.indexOf(normalizedLabel);

                            entity = normalizedString
                                    .substring(index + normalizedLabel.length())
                                    .trim();

                            break;
                        }
                    }
                }

                // tenta descobrir imposto
                String extractedImposto =
                        extractImposto(normalizedString);

                if (!StringUtils.isBlank(extractedImposto)) {
                    imposto = extractedImposto;
                }

                // encontrou ambos
                if (!StringUtils.isBlank(entity)
                        && !StringUtils.isBlank(imposto)) {

                    availableEntities =
                            AvailableEntities.getEntity(
                                    entity,
                                    imposto
                            );

                    if (availableEntities != null) {
                        break;
                    }
                }
            }

            // encontrou handler
            if (availableEntities != null) {

                return availableEntities
                        .getEntityHandler()
                        .handle(
                                lines,
                                guia,
                                arrecadador,
                                estabelecimento
                        );
            }
        }
        return false;
    }

    private static String extractEntity(String text) {
        String[] patterns = {
                "(.*?) v1.0",
                "municipio de (.*?) pr",
                "municipal de (.*?) rj",
                " de (.*?) - estado",
                " de (.*?) estado de sao paulo",
                " de (.*?)/",
                " de (.*?) - secretaria",
                " de (.*?) secretaria",
                " de (.*?) -",
                " de (.*?) mg",
                " de (.*?) sp",
                " de (.*?) mt",
                " de (.*?) go",
                "(.*?) / mt",
                "(.*?) /",
                " de (.*?)",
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

    private static String extractImposto(String text) {

        String normalized =
                ConvertValues.normalizeString(text);

        for (String label : CommonDictionary.GUIAS_IMPOSTO_LABEL) {

            String normalizedLabel =
                    ConvertValues.normalizeString(label);

            if (normalized.contains(normalizedLabel)) {
                return label;
            }
        }

        return null;
    }
}
