package br.com.onebyone.auto4doc.messaging.handlerBoletos;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.BoletoEntity;
import br.com.onebyone.auto4doc.db.entity.BeneficiarioEntity;
import br.com.onebyone.auto4doc.messaging.dictionaryBoletos.BancoDoBrasilDictionary;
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
public class BancoDoBrasilHandler implements BankHandler {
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

            if (TextSimilarityComparator.findSimilarity(BancoDoBrasilDictionary.CODIGO_BARRAS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BancoDoBrasilDictionary.CODIGO_BARRAS)) {
                boleto.setCodigoBarras(content.get(i + 2).replaceAll("[\\s.,]", ""));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BancoDoBrasilDictionary.BENEFICIARIO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BancoDoBrasilDictionary.BENEFICIARIO)) {
                beneficiario.setNome(content.get(i + 4));
                indexVisited.add(i + 4);
                continue;
            }

            if (normalizedContent.endsWith(BancoDoBrasilDictionary.ESPECIE_MOEDA) && labelVisited.add(BancoDoBrasilDictionary.ESPECIE_MOEDA)) {
                boleto.setEspecieMoeda(content.get(i + 4));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BancoDoBrasilDictionary.NOSSO_NUMERO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BancoDoBrasilDictionary.NOSSO_NUMERO)) {
                if (content.get(i + 4).contains("Número")) {
                    boleto.setNossoNumero(content.get(i + 3));
                    indexVisited.add(i + 3);
                } else {
                    boleto.setNossoNumero(content.get(i + 4));
                    indexVisited.add(i + 4);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BancoDoBrasilDictionary.NUMERO_DOCUMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BancoDoBrasilDictionary.NUMERO_DOCUMENTO)) {
                boleto.setNumeroDocumento(content.get(i + 5));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BancoDoBrasilDictionary.CPF_CNPJ_BENEFICIARIO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BancoDoBrasilDictionary.CPF_CNPJ_BENEFICIARIO)) {
                int numberOfLines = i + 5;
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

            if (TextSimilarityComparator.findSimilarity(BancoDoBrasilDictionary.DATA_VENCIMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BancoDoBrasilDictionary.DATA_VENCIMENTO)) {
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

            if (TextSimilarityComparator.findSimilarity(BancoDoBrasilDictionary.VALOR_DOCUMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BancoDoBrasilDictionary.VALOR_DOCUMENTO)) {
                if (content.get(i + 5).contains("Desconto")) {
                    boleto.setValorDocumento(convertValueToDouble(content.get(i + 4)));
                    indexVisited.add(i + 4);
                } else {
                    boleto.setValorDocumento(convertValueToDouble(content.get(i + 5)));
                    indexVisited.add(i + 5);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BancoDoBrasilDictionary.DESCONTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BancoDoBrasilDictionary.DESCONTO)) {
                boleto.setValorDesconto(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BancoDoBrasilDictionary.DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BancoDoBrasilDictionary.DEDUCOES)) {
                if (content.get(i + 7).contains("Pagador")) continue;
                boleto.setValorDeducao(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BancoDoBrasilDictionary.MULTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BancoDoBrasilDictionary.MULTA)) {
                if (content.get(i + 6).contains("Pagador")) {
                    boleto.setValorMulta(convertValueToDouble(content.get(i + 4)));
                    indexVisited.add(i + 4);
                } else {
                    boleto.setValorMulta(convertValueToDouble(content.get(i + 5)));
                    indexVisited.add(i + 5);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BancoDoBrasilDictionary.ACRESCIMOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BancoDoBrasilDictionary.ACRESCIMOS)) {
                if (content.get(i + 5).contains("Pagador")) continue;
                boleto.setValorAcrescimo(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BancoDoBrasilDictionary.VALOR_COBRADO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BancoDoBrasilDictionary.VALOR_COBRADO)) {
                if (content.get(i + 4).contains("Pagador")) {
                    boleto.setValorCobrado(convertValueToDouble(content.get(i + 3)));
                    indexVisited.add(i + 3);
                    indexVisited.add(i + 4);
                } else {
                    boleto.setValorCobrado(convertValueToDouble(content.get(i + 5)));
                    indexVisited.add(i + 5);
                    indexVisited.add(i + 6);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BancoDoBrasilDictionary.DATA_DOCUMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BancoDoBrasilDictionary.DATA_DOCUMENTO)) {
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

            if (TextSimilarityComparator.findSimilarity(BancoDoBrasilDictionary.ESPECIE_DOCUMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BancoDoBrasilDictionary.ESPECIE_DOCUMENTO)) {
                boleto.setEspecieDocumento(content.get(i + 6));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BancoDoBrasilDictionary.ACEITE, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BancoDoBrasilDictionary.ACEITE)) {
                boleto.setAceite(content.get(i + 6));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BancoDoBrasilDictionary.DATA_PROCESSAMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BancoDoBrasilDictionary.DATA_PROCESSAMENTO)) {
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

            if (TextSimilarityComparator.findSimilarity(BancoDoBrasilDictionary.CARTEIRA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BancoDoBrasilDictionary.CARTEIRA)) {
                if (convertValueToDouble(content.get(i + 6)) > 0) {
                    boleto.setCarteira(content.get(i + 6));
                    indexVisited.add(i + 6);
                } else {
                    boleto.setCarteira(content.get(i + 5));
                    indexVisited.add(i + 5);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BancoDoBrasilDictionary.PAGADOR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BancoDoBrasilDictionary.PAGADOR)) {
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

                if (content.get(i + 1).contains("-")) {
                    String[] pagador = content.get(i + 1).split("-");
                    estabelecimento.setNome(pagador[0].trim());
                } else {
                    String pagador = content.get(i + 1).replaceAll("[0-9]", "");
                    estabelecimento.setNome(pagador.trim());
                }
            }
        }
        return boleto.getCodigoBarras() != null;
    }
}

