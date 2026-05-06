package br.com.onebyone.auto4doc.messaging.handlerBoletos;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.BoletoEntity;
import br.com.onebyone.auto4doc.db.entity.BeneficiarioEntity;
import br.com.onebyone.auto4doc.messaging.dictionaryBoletos.BradescoDictionary;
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
public class BradescoHandler implements BankHandler {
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

            if (TextSimilarityComparator.findSimilarity(BradescoDictionary.CODIGO_BARRAS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BradescoDictionary.CODIGO_BARRAS)) {
                boleto.setCodigoBarras(content.get(i + 2).replaceAll("[\\s.,]", ""));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BradescoDictionary.BENEFICIARIO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BradescoDictionary.BENEFICIARIO)) {
                beneficiario.setNome(content.get(i + 5));
                indexVisited.add(i + 5);
                continue;
            }

            if (normalizedContent.endsWith(BradescoDictionary.ESPECIE_MOEDA) && labelVisited.add(BradescoDictionary.ESPECIE_MOEDA)) {
                boleto.setEspecieMoeda(content.get(i + 5));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BradescoDictionary.NOSSO_NUMERO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BradescoDictionary.NOSSO_NUMERO)) {
                if (content.get(i + 4).contains("documento")) {
                    boleto.setNossoNumero(content.get(i + 3));
                    indexVisited.add(i + 3);
                } else {
                    boleto.setNossoNumero(content.get(i + 4));
                    indexVisited.add(i + 4);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BradescoDictionary.NUMERO_DOCUMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BradescoDictionary.NUMERO_DOCUMENTO)) {
                boleto.setNumeroDocumento(content.get(i + 4));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BradescoDictionary.CPF_CNPJ_BENEFICIARIO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BradescoDictionary.CPF_CNPJ_BENEFICIARIO)) {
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

            if (TextSimilarityComparator.findSimilarity(BradescoDictionary.DATA_VENCIMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BradescoDictionary.DATA_VENCIMENTO)) {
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

            if (TextSimilarityComparator.findSimilarity(BradescoDictionary.VALOR_DOCUMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BradescoDictionary.VALOR_DOCUMENTO)) {
                if (content.get(i + 4).contains("Desconto")) {
                    boleto.setValorDocumento(convertValueToDouble(content.get(i + 3)));
                    indexVisited.add(i + 3);
                } else {
                    boleto.setValorDocumento(convertValueToDouble(content.get(i + 4)));
                    indexVisited.add(i + 4);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BradescoDictionary.DESCONTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BradescoDictionary.DESCONTO)) {
                if (content.get(i + 6).contains("Pagador")) continue;
                boleto.setValorDesconto(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BradescoDictionary.DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BradescoDictionary.DEDUCOES)) {
                if (content.get(i + 5).contains("Pagador")) continue;
                boleto.setValorDeducao(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BradescoDictionary.MULTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BradescoDictionary.MULTA)) {
                if (content.get(i + 4).contains("Pagador")) continue;
                boleto.setValorMulta(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BradescoDictionary.ACRESCIMOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BradescoDictionary.ACRESCIMOS)) {
                if (content.get(i + 3).contains("Pagador")) continue;
                boleto.setValorAcrescimo(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BradescoDictionary.VALOR_COBRADO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BradescoDictionary.VALOR_COBRADO)) {
                if (content.get(i + 1).contains("Pagador")) {
                    indexVisited.add(i + 1);
                    continue;
                }
                if (content.get(i + 2).contains("Pagador")) {
                    boleto.setValorCobrado(convertValueToDouble(content.get(i + 1)));
                    indexVisited.add(i + 1);
                    indexVisited.add(i + 2);
                    continue;
                }
                boleto.setValorCobrado(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BradescoDictionary.DATA_DOCUMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BradescoDictionary.DATA_DOCUMENTO)) {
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

            if (TextSimilarityComparator.findSimilarity(BradescoDictionary.ESPECIE_DOCUMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BradescoDictionary.ESPECIE_DOCUMENTO)) {
                boleto.setEspecieDocumento(content.get(i + 6));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BradescoDictionary.ACEITE, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BradescoDictionary.ACEITE)) {
                boleto.setAceite(content.get(i + 6));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BradescoDictionary.DATA_PROCESSAMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BradescoDictionary.DATA_PROCESSAMENTO)) {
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

            if (TextSimilarityComparator.findSimilarity(BradescoDictionary.CARTEIRA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BradescoDictionary.CARTEIRA)) {
                if (convertValueToDouble(content.get(i + 6)) > 0) {
                    boleto.setCarteira(content.get(i + 6));
                    indexVisited.add(i + 6);
                } else {
                    boleto.setCarteira(content.get(i + 5));
                    indexVisited.add(i + 5);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(BradescoDictionary.PAGADOR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(BradescoDictionary.PAGADOR)) {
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

                if (content.get(i + 2).contains("CPF/CNPJ")) {
                    String[] pagador = content.get(i + 2).split("CPF/CNPJ");
                    estabelecimento.setNome(pagador[0].trim());
                } else {
                    String pagador = content.get(i + 2).replaceAll("[0-9]", "");
                    estabelecimento.setNome(pagador.trim());
                }
            }
        }
        return boleto.getCodigoBarras() != null;
    }
}

