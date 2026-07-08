package br.com.onebyone.auto4doc.messaging.notaDebito.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.NotaDebitoEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.notaDebito.dictionary.DHLDictionary;
import br.com.onebyone.auto4doc.util.DateValidatorUsingDateTimeFormatter;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.model.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.model.ConvertValues.normalizeString;

@Slf4j
public class DHLHandler implements SupplierHandler{
    @Override
    public boolean handle(List<String> content, NotaDebitoEntity notaDebito, AgenteEntity fornecedor, EstabelecimentoEntity estabelecimento) {
        Locale brazilLocale = new Locale("pt", "BR");
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        fornecedor.setNome("DHL GLOBAL FORWARDING BRAZIL LOGISTICS LTDA.");

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (normalizedContent.startsWith(DHLDictionary.NUMERO) && labelVisited.add(DHLDictionary.NUMERO)) {
                notaDebito.setNumeroNota(normalizedContent.split(" ")[1]);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DHLDictionary.DATA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DHLDictionary.DATA_EMISSAO)) {
                int numberOfLines = i + 8;
                DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateFormat);
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (dateValidator.isValid(content.get(line))) {
                        notaDebito.setDhEmissao(LocalDate.parse(content.get(line), dateFormat));
                        indexVisited.add(line);
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DHLDictionary.DATA_VENCIMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DHLDictionary.DATA_VENCIMENTO)) {
                int numberOfLines = i + 8;
                DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateFormat);
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (dateValidator.isValid(content.get(line))) {
                        notaDebito.setDataVencimento(LocalDate.parse(content.get(line), dateFormat));
                        indexVisited.add(line);
                        break;
                    }
                }
                continue;
            }

            if (normalizedContent.startsWith(DHLDictionary.FORNECEDOR_CNPJ) && labelVisited.add(DHLDictionary.FORNECEDOR_CNPJ)) {
                String cnpj = getCnpj(normalizedContent);
                notaDebito.setFornecedor(cnpj);
                fornecedor.setId(cnpj);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DHLDictionary.CLIENTE_NOME, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DHLDictionary.CLIENTE_NOME)) {
                estabelecimento.setNome(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DHLDictionary.CLIENTE_CNPJ, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DHLDictionary.CLIENTE_CNPJ)) {
                String cnpj = getCnpj(content.get(i + 1));
                notaDebito.setEstabelecimento(cnpj);
                estabelecimento.setId(cnpj);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DHLDictionary.VALOR_DOCUMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DHLDictionary.VALOR_DOCUMENTO)) {
                notaDebito.setValorND(convertValueToDouble(content.get(i + 1), 2));
                indexVisited.add(i + 1);
            }
        }

        return notaDebito.getNumeroNota() != null;
    }
}
