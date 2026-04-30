package br.com.onebyone.auto4doc.messaging.handlerBoletos;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.BoletoEntity;
import br.com.onebyone.auto4doc.db.entity.BeneficiarioEntity;
import br.com.onebyone.auto4doc.messaging.dictionaryBoletos.BNDESDictionary;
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
public class BNDESHandler implements BankHandler {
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

            if (TextSimilarityComparator.findSimilarity(BNDESDictionary.CODIGO_BARRAS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BNDESDictionary.CODIGO_BARRAS)) {
                boleto.setCodigoBarras(content.get(i + 2).replaceAll("[\\s.,]", ""));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BNDESDictionary.BENEFICIARIO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BNDESDictionary.BENEFICIARIO)) {
                beneficiario.setNome(content.get(i + 2));
                indexVisited.add(i + 2);
                continue;
            }

            if (normalizedContent.startsWith(BNDESDictionary.CPF_CNPJ_BENEFICIARIO) && labelVisited.add(BNDESDictionary.CPF_CNPJ_BENEFICIARIO)) {
                int numberOfLines = i + 4;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String cnpj = getCnpj(content.get(line));
                    if (cnpj != null) {
                        cnpj = cnpj.replaceAll("[^0-9]", "");
                        beneficiario.setId(cnpj);
                        boleto.setBeneficiario(cnpj);
                        break;
                    }
                }
                continue;
            }

            if (normalizedContent.startsWith(BNDESDictionary.PAGADOR) && labelVisited.add(BNDESDictionary.PAGADOR)) {
                int numberOfLines = i + 2;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String cnpj = getCnpj(content.get(line));
                    if (cnpj != null) {
                        cnpj = cnpj.replaceAll("[^0-9]", "");
                        estabelecimento.setId(cnpj);
                        boleto.setEstabelecimento(cnpj);
                        break;
                    }
                }

                if (content.get(i + 1).contains("/")) {
                    String[] pagador = content.get(i + 1).split("/");
                    estabelecimento.setNome(pagador[0].trim());
                } else {
                    String pagador = content.get(i + 1).replaceAll("[0-9]", "");
                    estabelecimento.setNome(pagador.trim());
                }
            }

            if (TextSimilarityComparator.findSimilarity(BNDESDictionary.NOSSO_NUMERO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BNDESDictionary.NOSSO_NUMERO)) {
                boleto.setNossoNumero(content.get(i + 4));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BNDESDictionary.DATA_VENCIMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BNDESDictionary.DATA_VENCIMENTO)) {
                int numberOfLines = i + 4;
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

            if (TextSimilarityComparator.findSimilarity(BNDESDictionary.NUMERO_DOCUMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BNDESDictionary.NUMERO_DOCUMENTO)) {
                boleto.setNumeroDocumento(content.get(i + 4));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BNDESDictionary.VALOR_DOCUMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BNDESDictionary.VALOR_DOCUMENTO)) {
                boleto.setValorDocumento(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BNDESDictionary.DATA_DOCUMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BNDESDictionary.DATA_DOCUMENTO)) {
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

            if (TextSimilarityComparator.findSimilarity(BNDESDictionary.ESPECIE_DOCUMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BNDESDictionary.ESPECIE_DOCUMENTO)) {
                if (content.get(i + 6).equals("S")) continue;
                if (content.get(i + 6).equals("N")) continue;
                if (content.get(i + 6).matches(".*\\d.*")) continue;
                boleto.setEspecieDocumento(content.get(i + 6));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BNDESDictionary.ACEITE, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BNDESDictionary.ACEITE)) {
                if (content.get(i + 6).matches(".*\\d.*")) continue;
                boleto.setAceite(content.get(i + 6));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BNDESDictionary.DATA_PROCESSAMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BNDESDictionary.DATA_PROCESSAMENTO)) {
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

            if (TextSimilarityComparator.findSimilarity(BNDESDictionary.CARTEIRA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BNDESDictionary.CARTEIRA)) {
                if (content.get(i + 6).contains("$")) continue;
                boleto.setCarteira(content.get(i + 6));
                indexVisited.add(i + 6);
                continue;
            }

            if (normalizedContent.endsWith(BNDESDictionary.ESPECIE_MOEDA) && labelVisited.add(BNDESDictionary.ESPECIE_MOEDA)) {
                if (content.get(i + 5).contains("$")) {
                    boleto.setEspecieMoeda(content.get(i + 5));
                    indexVisited.add(i + 5);
                } else {
                    boleto.setEspecieMoeda(content.get(i + 6));
                    indexVisited.add(i + 6);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BNDESDictionary.DESCONTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BNDESDictionary.DESCONTO)) {
                boleto.setValorDesconto(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BNDESDictionary.ACRESCIMOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BNDESDictionary.ACRESCIMOS)) {
                boleto.setValorAcrescimo(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BNDESDictionary.VALOR_COBRADO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BNDESDictionary.VALOR_COBRADO)) {
                boleto.setValorCobrado(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
            }
        }
        return boleto.getCodigoBarras() != null;
    }
}

