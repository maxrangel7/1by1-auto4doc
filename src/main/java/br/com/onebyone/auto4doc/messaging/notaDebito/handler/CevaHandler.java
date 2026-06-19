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
                .appendPattern("dd-MMM-yyyy")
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
                notaDebito.setNumero(content.get(i + 2).replaceAll("[A-Za-z]",""));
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

//            if (TextSimilarityComparator.findSimilarity(CevaDictionary.DATA_VENCIMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(CevaDictionary.DATA_VENCIMENTO)) {
//                int numberOfLines = i + 3;
//                DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateFormat);
//                for (int line = i + 1; line <= numberOfLines; line++) {
//                    if (dateValidator.isValid(content.get(line))) {
//                        notaDebito.setDataVencimento(LocalDate.parse(content.get(line), dateFormat));
//                        indexVisited.add(line);
//                        break;
//                    }
//                }
//                continue;
//            }
//
//            if (TextSimilarityComparator.findSimilarity(CevaDictionary.VALOR_DOCUMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(CevaDictionary.VALOR_DOCUMENTO)) {
//                if (content.get(i + 3).contains("Data Emissão")) {
//                    notaDebito.setValorDocumento(convertValueToDouble(content.get(i + 2), 2));
//                    indexVisited.add(i + 2);
//                    continue;
//                }
//                notaDebito.setValorDocumento(convertValueToDouble(content.get(i + 3), 2));
//                indexVisited.add(i + 3);
//                continue;
//            }
//
//            if (normalizedContent.startsWith(CevaDictionary.CADASTRO) && labelVisited.add(CevaDictionary.CADASTRO)) {
//                if (content.get(i + 6).matches("^[A-Z].*")) continue;
//                notaDebito.setCadastro(content.get(i + 6));
//                indexVisited.add(i + 6);
//                continue;
//            }
//
//            if (TextSimilarityComparator.findSimilarity(CevaDictionary.VALOR_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON) {
//                notaDebito.setValorDeducoes(convertValueToDouble(content.get(i + 1), 2));
//                indexVisited.add(i + 1);
//                continue;
//            }
//
//            if (normalizedContent.startsWith(CevaDictionary.VALOR_MULTA) && labelVisited.add(CevaDictionary.VALOR_MULTA)) {
//                notaDebito.setValorMulta(convertValueToDouble(content.get(i + 1), 2));
//                indexVisited.add(i + 1);
//                continue;
//            }
//
//            if (TextSimilarityComparator.findSimilarity(CevaDictionary.VALOR_ACRESCIMO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(CevaDictionary.VALOR_ACRESCIMO)) {
//                notaDebito.setValorAcrescimo(convertValueToDouble(content.get(i + 1)));
//                indexVisited.add(i + 1);
//                continue;
//            }
//
//            if (TextSimilarityComparator.findSimilarity(CevaDictionary.VALOR_COBRADO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(CevaDictionary.VALOR_COBRADO)) {
//                if (convertValueToDouble(content.get(i + 1)) > 0) {
//                    notaDebito.setValorCobrado(convertValueToDouble(content.get(i + 1)));
//                    indexVisited.add(i + 1);
//                } else {
//                    notaDebito.setValorCobrado(convertValueToDouble(content.get(i + 2)));
//                    indexVisited.add(i + 2);
//                }
//                continue;
//            }
//
//            if (normalizedContent.startsWith(CevaDictionary.CONTRIBUINTE_NOME) && labelVisited.add(CevaDictionary.CONTRIBUINTE_NOME)) {
//                estabelecimento.setNome(content.get(i + 1));
//                int numberOfLines = i + 5;
//                for (int line = i + 1; line <= numberOfLines; line++) {
//                    String cnpj = getCnpj(content.get(line));
//                    if (cnpj != null) {
//                        cnpj = cnpj.replaceAll("[^0-9]", "");
//                        estabelecimento.setId(cnpj);
//                        notaDebito.setEstabelecimento(cnpj);
//                        break;
//                    }
//                }
//            }
        }

        return notaDebito.getNumero() != null;
    }
}
