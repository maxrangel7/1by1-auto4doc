package br.com.onebyone.auto4doc.messaging.notaDebito.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.NotaDebitoEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.notaDebito.dictionary.CevaDictionary;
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
public class CevaHandler implements SupplierHandler{
    @Override
    public boolean handle(List<String> content, NotaDebitoEntity notaDebito, AgenteEntity fornecedor, EstabelecimentoEntity estabelecimento) {
        Locale brazilLocale = new Locale("pt", "BR");
        DateTimeFormatter dateFormat = new DateTimeFormatterBuilder()
                .parseCaseInsensitive()
                .appendPattern("dd-MMM-yy")
                .toFormatter(brazilLocale);
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        fornecedor.setNome("CEVA FREIGHT MANAGEMENT DO BRASIL LTDA");

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (normalizedContent.equals(CevaDictionary.NUMERO) && labelVisited.add(CevaDictionary.NUMERO)) {
                notaDebito.setNumeroNota(content.get(i + 2).replaceAll("[A-Za-z]",""));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(CevaDictionary.DATA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(CevaDictionary.DATA_EMISSAO)) {
                int numberOfLines = i + 3;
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

            if (TextSimilarityComparator.findSimilarity(CevaDictionary.DATA_VENCIMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(CevaDictionary.DATA_VENCIMENTO)) {
                int numberOfLines = i + 3;
                DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateFormat);
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (dateValidator.isValid(content.get(line))) {
                        notaDebito.setDataVencimento(LocalDate.parse(content.get(line), dateFormat));
                        estabelecimento.setNome(content.get(line + 1));
                        indexVisited.add(line);
                        break;
                    }
                }
                continue;
            }

            if (normalizedContent.startsWith(CevaDictionary.CNPJ) && labelVisited.add(CevaDictionary.CNPJ)) {
                String cnpj = getCnpj(normalizedContent);
                notaDebito.setEstabelecimento(cnpj);
                estabelecimento.setId(cnpj);
                continue;
            }

            if (normalizedContent.startsWith(CevaDictionary.CNPJ_2) && labelVisited.add(CevaDictionary.CNPJ_2)) {
                String cnpj = getCnpj(content.get(i - 1));
                notaDebito.setFornecedor(cnpj);
                fornecedor.setId(cnpj);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(CevaDictionary.VALOR_DOCUMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(CevaDictionary.VALOR_DOCUMENTO)) {
                notaDebito.setValorND(convertValueToDouble(content.get(i + 3), 2));
                indexVisited.add(i + 3);
            }
        }

        return notaDebito.getNumeroNota() != null;
    }
}
