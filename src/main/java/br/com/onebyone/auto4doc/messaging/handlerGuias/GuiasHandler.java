package br.com.onebyone.auto4doc.messaging.handlerGuias;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.GuiasEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.TextractHandlerException;
import br.com.onebyone.auto4doc.messaging.dictionary.CommonDictionary;
import br.com.onebyone.auto4doc.messaging.handler.ConvertValues;
import br.com.onebyone.auto4doc.service.MunicipioService;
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
                            || toFilter.contains("arrecadacao");
                })
                .collect(toMap(
                        Function.identity(),                           // Mantém a chave original
                        index -> ConvertValues.normalizeString(contentLines.get(index)),  // Normaliza o valor
                        (e1, e2) -> e1,                               // Em caso de colisão de chave (não é comum aqui)
                        LinkedHashMap::new                            // Usa LinkedHashMap para preservar a ordem
                ));


        for (Integer key : potentialContent.keySet()) {

            String line = potentialContent.get(key);

            if (StringUtils.isBlank(line)) {
                continue;
            }

            // Procura labels conhecidas
            for (String label : CommonDictionary.GUIAS_LABEL) {

                if (!line.startsWith(label)
                        && !line.contains(label)) {
                    continue;
                }

                String entity = extractEntity(line);

                // fallback
                if (StringUtils.isBlank(entity)) {

                    if (line.contains(label)) {

                        int index = line.indexOf(label);

                        entity = line
                                .substring(index + label.length())
                                .trim();
                    }
                }

                AvailableEntities availableEntities = null;

                // Tentativa direta
                if (!StringUtils.isBlank(entity)) {

                    availableEntities =
                            availableEntities.getEntity(entity);
                }

                // OCR costuma quebrar linhas
                // então tenta procurar próximas linhas
                if (availableEntities == null) {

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

                        entity = extractEntity(normalizedString);

                        if (StringUtils.isBlank(entity)) {
                            entity = normalizedString;
                        }

                        availableEntities =
                                availableEntities.getEntity(entity);

                        if (availableEntities != null) {
                            break;
                        }
                    }
                }

                // Encontrou handler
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
}
