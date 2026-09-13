package br.com.onebyone.auto4doc.messaging.guias.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.GuiasEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.TextractHandlerException;
import br.com.onebyone.auto4doc.messaging.model.CommonDictionary;
import br.com.onebyone.auto4doc.messaging.model.ConvertValues;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

import static java.util.stream.Collectors.toMap;

@Component
public class GuiasHandler {

    private static final Integer MAX_ATTEMPTS_ENTITIES = 5;
    private static final String BREAK_LINE = "\n";

    public static Boolean handleGuiaInformation(
            String content,
            GuiasEntity guia,
            AgenteEntity arrecadador,
            EstabelecimentoEntity estabelecimento
    ) throws TextractHandlerException {

        if (StringUtils.isBlank(content)) {
            return false;
        }

        String[] linesAsArray = content.split(BREAK_LINE);
        List<String> lines = Arrays.asList(linesAsArray);

        Map<Integer, String> contentLines = IntStream
                .range(0, linesAsArray.length)
                .boxed()
                .collect(toMap(
                        Function.identity(),
                        index -> linesAsArray[index]
                ));

        /*
         * Procura linhas potencialmente relacionadas à ENTIDADE.
         */
        Map<Integer, String> potentialEntityContent = contentLines
                .entrySet()
                .stream()
                .filter(entry -> isPotentialEntityLine(entry.getValue()))
                .collect(toMap(
                        Map.Entry::getKey,
                        entry -> ConvertValues.normalizeString(entry.getValue()),
                        (e1, e2) -> e1,
                        LinkedHashMap::new
                ));

        /*
         * Procura linhas potencialmente relacionadas ao IMPOSTO.
         */
        Map<Integer, String> potentialImpostoContent = contentLines
                .entrySet()
                .stream()
                .filter(entry -> isPotentialImpostoLine(entry.getValue()))
                .collect(toMap(
                        Map.Entry::getKey,
                        entry -> ConvertValues.normalizeString(entry.getValue()),
                        (e1, e2) -> e1,
                        LinkedHashMap::new
                ));

        /*
         * Primeiro identifica a entidade.
         */
        String entity = extractEntityFromContent(
                potentialEntityContent,
                contentLines
        );

        if (StringUtils.isBlank(entity)) {
            return false;
        }

        /*
         * Depois identifica o imposto.
         */
        String imposto = extractImpostoFromContent(
                potentialImpostoContent,
                contentLines
        );

        if (StringUtils.isBlank(imposto)) {
            return false;
        }

        /*
         * Procura a combinação ENTIDADE + IMPOSTO.
         */
        AvailableEntities availableEntities =
                AvailableEntities.getEntity(
                        entity,
                        imposto
                );

        /*
         * Não existe handler para essa combinação.
         */
        if (availableEntities == null) {
            return false;
        }

        /*
         * Executa o handler específico.
         */
        return availableEntities
                .getEntityHandler()
                .handle(
                        lines,
                        guia,
                        arrecadador,
                        estabelecimento
                );
    }

    /**
     * Verifica se uma linha pode conter informações da entidade.
     */
    private static boolean isPotentialEntityLine(String line) {

        String normalized =
                ConvertValues.normalizeString(line);

        return normalized.contains("prefeitura")
                || normalized.contains("municipio")
                || normalized.contains("governo")
                || normalized.contains("ministerio")
                || normalized.contains("secretaria da fazenda")
                || normalized.contains("secretaria municipal")
                || normalized.contains("receita federal")
                || normalized.contains("guia de recolhimento do estado do")
                || normalized.contains("guia nacional de recolhimento de tributos estaduais");
    }

    /**
     * Verifica se uma linha pode conter informações do imposto.
     */
    private static boolean isPotentialImpostoLine(String line) {

        String normalized =
                ConvertValues.normalizeString(line);

        /*
         * Primeiro verifica diretamente todos os impostos
         * cadastrados no dicionário.
         */
        for (String label : CommonDictionary.GUIAS_IMPOSTO_LABEL) {

            String normalizedLabel =
                    ConvertValues.normalizeString(label);

            if (normalized.contains(normalizedLabel)) {
                return true;
            }
        }

        /*
         * Palavras genéricas relacionadas a guias/impostos.
         */
        return normalized.contains("guia de recolhimento")
                || normalized.contains("divida ativa")
                || normalized.contains("issqn e taxas")
                || normalized.contains("arrecadacao")
                || normalized.contains("fgts");
    }

    /**
     * Procura a entidade nas linhas potencialmente relacionadas
     * à entidade e nas próximas linhas.
     */
    private static String extractEntityFromContent(
            Map<Integer, String> potentialEntityContent,
            Map<Integer, String> contentLines
    ) {

        for (Integer key : potentialEntityContent.keySet()) {

            for (int i = 0; i < MAX_ATTEMPTS_ENTITIES; i++) {

                int currentIndex = key + i;

                if (!contentLines.containsKey(currentIndex)) {
                    break;
                }

                String currentLine =
                        contentLines.get(currentIndex);

                if (StringUtils.isBlank(currentLine)) {
                    continue;
                }

                String normalizedString =
                        ConvertValues.normalizeString(currentLine);

                /*
                 * Primeira tentativa: Regex.
                 */
                String extractedEntity =
                        extractEntity(normalizedString);

                if (!StringUtils.isBlank(extractedEntity)) {
                    return extractedEntity;
                }

                /*
                 * Segunda tentativa: labels do dicionário.
                 */
                String entityByLabel =
                        extractEntityByLabel(normalizedString);

                if (!StringUtils.isBlank(entityByLabel)) {
                    return entityByLabel;
                }
            }
        }

        return null;
    }

    /**
     * Fallback para encontrar entidade utilizando os labels.
     */
    private static String extractEntityByLabel(String normalizedString) {

        for (String currentLabel : CommonDictionary.GUIAS_LABEL) {

            String normalizedLabel =
                    ConvertValues.normalizeString(currentLabel);

            if (normalizedString.contains(normalizedLabel)) {

                int index =
                        normalizedString.indexOf(normalizedLabel);

                return normalizedString
                        .substring(
                                index + normalizedLabel.length()
                        )
                        .trim();
            }
        }

        return null;
    }

    /**
     * Procura o imposto nas linhas potencialmente relacionadas
     * ao imposto.
     */
    private static String extractImpostoFromContent(
            Map<Integer, String> potentialImpostoContent,
            Map<Integer, String> contentLines
    ) {

        /*
         * Primeiro procura diretamente nas linhas identificadas
         * como candidatas.
         */
        for (Integer key : potentialImpostoContent.keySet()) {

            String currentLine =
                    contentLines.get(key);

            String imposto =
                    extractImposto(currentLine);

            if (!StringUtils.isBlank(imposto)) {
                return imposto;
            }

            /*
             * Caso a linha seja apenas algo como
             * "GUIA DE RECOLHIMENTO", procura nas próximas linhas.
             */
            for (int i = 1; i < MAX_ATTEMPTS_ENTITIES; i++) {

                int currentIndex = key + i;

                if (!contentLines.containsKey(currentIndex)) {
                    break;
                }

                String nextLine =
                        contentLines.get(currentIndex);

                imposto =
                        extractImposto(nextLine);

                if (!StringUtils.isBlank(imposto)) {
                    return imposto;
                }
            }
        }

        return null;
    }

    private static String extractEntity(String text) {

        if (text.contains("receita federal")) {
            return "receita federal";
        }

        if (text.contains("guia nacional de recolhimento de tributos estaduais")) {
            return "secretaria de estado da fazenda";
        }

        String[] patterns = {
                "(.*?) v1.0",
                "municipio de (.*?) pr",
                "municipal de (.*?) rj",
                " do municipio de (.*)",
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
                " do (.*)",
                " de (.*)"
        };

        for (String pattern : patterns) {

            Pattern p =
                    Pattern.compile(pattern);

            Matcher m =
                    p.matcher(text);

            if (m.find()) {

                String result =
                        m.group(1)
                                .replaceAll("\\s+$", "")
                                .trim();

                if (!StringUtils.isBlank(result)) {
                    return result;
                }
            }
        }

        return null;
    }

    private static String extractImposto(String text) {

        if (StringUtils.isBlank(text)) {
            return null;
        }

        String normalized =
                ConvertValues.normalizeString(text);

        for (String label :
                CommonDictionary.GUIAS_IMPOSTO_LABEL) {

            String normalizedLabel =
                    ConvertValues.normalizeString(label);

            if (normalized.contains(normalizedLabel)) {
                return label;
            }
        }

        return null;
    }
}