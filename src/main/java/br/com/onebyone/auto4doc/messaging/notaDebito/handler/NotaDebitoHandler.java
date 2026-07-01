package br.com.onebyone.auto4doc.messaging.notaDebito.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.NotaDebitoEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.TextractHandlerException;
import br.com.onebyone.auto4doc.messaging.model.CommonDictionary;
import br.com.onebyone.auto4doc.messaging.model.ConvertValues;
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
public class NotaDebitoHandler {

    private static final Integer MAX_ATTEMPTS_ENTITIES = 5;
    private static final String BREAK_LINE = "\n";

    public static Boolean handleNotaDebitoInformation(String content,
                                                      NotaDebitoEntity notaDebito,
                                                      AgenteEntity fornecedor,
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
                    return toFilter.contains("voicercom")
                            || toFilter.contains("ceva")
                            || toFilter.contains("dhl");
                })
                .collect(toMap(
                        Function.identity(),                           // Mantém a chave original
                        index -> ConvertValues.normalizeString(contentLines.get(index)),  // Normaliza o valor
                        (e1, e2) -> e1,                               // Em caso de colisão de chave (não é comum aqui)
                        LinkedHashMap::new                            // Usa LinkedHashMap para preservar a ordem
                ));

        String fornecedorNome = null;

        AvailableSuppliers availableSuppliers = null;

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

                // tenta descobrir fornecedorNome
                String extractedSupplier =
                        extractSupplier(normalizedString);

                if (!StringUtils.isBlank(extractedSupplier)) {
                    fornecedorNome = extractedSupplier;
                }

                // encontrou ambos
                if (!StringUtils.isBlank(fornecedorNome)) {

                    availableSuppliers =
                            AvailableSuppliers.getSupplier(
                                    fornecedorNome
                            );

                    if (availableSuppliers != null) {
                        break;
                    }
                }
            }

            // encontrou handler
            if (availableSuppliers != null) {

                return availableSuppliers
                        .getSupplierHandler()
                        .handle(
                                lines,
                                notaDebito,
                                fornecedor,
                                estabelecimento
                        );
            }
        }
        return false;
    }

    private static String extractSupplier(String text) {

        String normalized =
                ConvertValues.normalizeString(text);

        for (String label : CommonDictionary.NOTA_DEBITO_LABEL) {

            String normalizedLabel =
                    ConvertValues.normalizeString(label);

            if (normalized.contains(normalizedLabel)) {
                return label;
            }
        }

        return null;
    }
}
