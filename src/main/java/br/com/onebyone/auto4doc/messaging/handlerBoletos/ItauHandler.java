package br.com.onebyone.auto4doc.messaging.handlerBoletos;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.BoletoEntity;
import br.com.onebyone.auto4doc.db.entity.BeneficiarioEntity;
import br.com.onebyone.auto4doc.messaging.dictionaryBoletos.ItauDictionary;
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
public class ItauHandler implements BankHandler {
    @Override
    public boolean handle(List<String> content, BoletoEntity boleto, BeneficiarioEntity beneficiario, EstabelecimentoEntity estabelecimento) {
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (normalizedContent.startsWith(ItauDictionary.CODIGO_BARRAS) && labelVisited.add(ItauDictionary.CODIGO_BARRAS)) {
                boleto.setCodigoBarras(content.get(i + 2).replaceAll("[\\s.,]", ""));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(ItauDictionary.DATA_VENCIMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(ItauDictionary.DATA_VENCIMENTO)) {
                int numberOfLines = i + 5;
                DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateFormat);
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (dateValidator.isValid(content.get(line))) {
                        boleto.setDataVencimento(LocalDate.parse(content.get(line), dateFormat));
                        indexVisited.add(line);
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(ItauDictionary.BENEFICIARIO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(ItauDictionary.BENEFICIARIO)) {
                beneficiario.setNome(content.get(i + 2));
                indexVisited.add(i + 2);
                continue;
            }

            if (normalizedContent.startsWith(ItauDictionary.CPF_CNPJ_BENEFICIARIO) && labelVisited.add(ItauDictionary.CPF_CNPJ_BENEFICIARIO)) {
                String cnpj = getCnpj(normalizedContent);
                if (cnpj != null) {
                    cnpj = cnpj.replaceAll("[^0-9]", "");
                    beneficiario.setId(cnpj);
                    boleto.setBeneficiario(cnpj);
                } else {
                    cnpj = getCnpj(content.get(i + 1)).replaceAll("[^0-9]", "");
                    beneficiario.setId(cnpj);
                    boleto.setBeneficiario(cnpj);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(ItauDictionary.DATA_DOCUMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(ItauDictionary.DATA_DOCUMENTO)) {
                int numberOfLines = i + 6;
                DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateFormat);
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (dateValidator.isValid(content.get(line))) {
                        boleto.setDataDocumento(LocalDate.parse(content.get(line), dateFormat));
                        indexVisited.add(line);
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(ItauDictionary.NUMERO_DOCUMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(ItauDictionary.NUMERO_DOCUMENTO)) {
                boleto.setNumeroDocumento(content.get(i + 6));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(ItauDictionary.ESPECIE_DOCUMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(ItauDictionary.ESPECIE_DOCUMENTO)) {
                boleto.setEspecieDocumento(content.get(i + 6));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(ItauDictionary.ACEITE, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(ItauDictionary.ACEITE)) {
                boleto.setAceite(content.get(i + 6));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(ItauDictionary.DATA_PROCESSAMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(ItauDictionary.DATA_PROCESSAMENTO)) {
                int numberOfLines = i + 6;
                DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateFormat);
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (dateValidator.isValid(content.get(line))) {
                        boleto.setDataProcessamento(LocalDate.parse(content.get(line), dateFormat));
                        indexVisited.add(line);
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(ItauDictionary.NOSSO_NUMERO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(ItauDictionary.NOSSO_NUMERO)) {
                boleto.setNossoNumero(content.get(i + 6));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(ItauDictionary.CARTEIRA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(ItauDictionary.CARTEIRA)) {
                if (convertValueToDouble(content.get(i + 6)) > 0) {
                    boleto.setCarteira(content.get(i + 6));
                    indexVisited.add(i + 6);
                } else {
                    boleto.setCarteira(content.get(i + 5));
                    indexVisited.add(i + 5);
                }
                continue;
            }

            if (normalizedContent.endsWith(ItauDictionary.ESPECIE_MOEDA) && labelVisited.add(ItauDictionary.ESPECIE_MOEDA)) {
                if (content.get(i + 6).contains("$")) {
                    boleto.setEspecieMoeda(content.get(i + 6));
                    indexVisited.add(i + 6);
                    continue;
                }
                boleto.setEspecieMoeda(content.get(i + 5));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(ItauDictionary.DESCONTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(ItauDictionary.DESCONTO)) {
                boleto.setValorDocumento(convertValueToDouble(content.get(i - 2)));
                boleto.setValorDesconto(convertValueToDouble(content.get(i + 1)));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(ItauDictionary.MULTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(ItauDictionary.MULTA)) {
                boleto.setValorMulta(convertValueToDouble(content.get(i + 1)));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(ItauDictionary.VALOR_COBRADO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(ItauDictionary.VALOR_COBRADO)) {
                boleto.setValorCobrado(convertValueToDouble(content.get(i + 1)));
                continue;
            }

            if (normalizedContent.startsWith(ItauDictionary.PAGADOR) && labelVisited.add(ItauDictionary.PAGADOR)) {
                int numberOfLines = i + 3;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String cnpj = getCnpj(content.get(line));
                    if (cnpj != null) {
                        cnpj = cnpj.replaceAll("[^0-9]", "");
                        estabelecimento.setId(cnpj);
                        boleto.setEstabelecimento(cnpj);
                        break;
                    }
                }

                String[] pagador = normalizedContent.split(":");
                estabelecimento.setNome(pagador[1].trim());
            }
        }
        return boleto.getCodigoBarras() != null;
    }
}

