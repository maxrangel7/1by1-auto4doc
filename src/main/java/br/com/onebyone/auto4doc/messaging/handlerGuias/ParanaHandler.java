package br.com.onebyone.auto4doc.messaging.handlerGuias;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.GuiasEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.dictionaryGuias.ParanaDictionary;
import br.com.onebyone.auto4doc.util.DateValidatorUsingDateTimeFormatter;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class ParanaHandler implements EntityHandler{
    @Override
    public boolean handle(List<String> content, GuiasEntity guia, AgenteEntity arrecadador, EstabelecimentoEntity estabelecimento) {
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        arrecadador.setNome("Estado do Paraná");
        guia.setCodigoNumerico(content.get(0).replaceAll("[\\s.,-]", ""));

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (normalizedContent.startsWith(ParanaDictionary.NUMERO_GUIA) && labelVisited.add(ParanaDictionary.NUMERO_GUIA)) {
                guia.setNumeroGuia(normalizedContent.split(":")[1]);
                continue;
            }

            if (normalizedContent.contains(ParanaDictionary.CONTRIBUINTE_NOME) && labelVisited.add(ParanaDictionary.CONTRIBUINTE_NOME)) {
                estabelecimento.setNome(content.get(i + 2));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(ParanaDictionary.DATA_VALIDADE, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(ParanaDictionary.DATA_VALIDADE)) {
                int numberOfLines = i + 3;
                DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateFormat);
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (dateValidator.isValid(content.get(line))) {
                        guia.setDataVencimento(LocalDate.parse(content.get(line), dateFormat));
                        indexVisited.add(line);
                        break;
                    }
                }
                continue;
            }

            if (normalizedContent.contains(ParanaDictionary.ARRECADADOR) && labelVisited.add(ParanaDictionary.ARRECADADOR)) {
                String codigoArrecadador = content.get(i + 4).replaceAll("[^0-9]", "");
                arrecadador.setId(codigoArrecadador);
                guia.setArrecadador(codigoArrecadador);
                continue;
            }

            if (normalizedContent.startsWith(ParanaDictionary.CONTRIBUINTE_CNPJ) && labelVisited.add(ParanaDictionary.CONTRIBUINTE_CNPJ)) {
                int numberOfLines = i + 5;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String cnpj = getCnpj(content.get(line));
                    if (cnpj != null) {
                        cnpj = cnpj.replaceAll("[^0-9]", "");
                        estabelecimento.setId(cnpj);
                        guia.setEstabelecimento(cnpj);
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(ParanaDictionary.VALOR_DOCUMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(ParanaDictionary.VALOR_DOCUMENTO)) {
                guia.setValorDocumento(convertValueToDouble(content.get(i + 4), 2));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(ParanaDictionary.VALOR_RECEITA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(ParanaDictionary.VALOR_RECEITA)) {
                guia.setValorReceita(convertValueToDouble(content.get(i + 4), 2));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(ParanaDictionary.VALOR_MULTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(ParanaDictionary.VALOR_MULTA)) {
                guia.setValorMulta(convertValueToDouble(content.get(i + 2)));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(ParanaDictionary.VALOR_ACRESCIMO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(ParanaDictionary.VALOR_ACRESCIMO)) {
                guia.setValorAcrescimo(convertValueToDouble(content.get(i + 3)));
                indexVisited.add(i + 3);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(ParanaDictionary.VALOR_JUROS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(ParanaDictionary.VALOR_JUROS)) {
                guia.setValorJuros(convertValueToDouble(content.get(i + 3)));
                indexVisited.add(i + 3);
            }
        }

        return guia.getCodigoNumerico() != null;
    }
}
