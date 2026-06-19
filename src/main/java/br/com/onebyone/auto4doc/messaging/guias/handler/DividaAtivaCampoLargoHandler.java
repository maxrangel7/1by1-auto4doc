package br.com.onebyone.auto4doc.messaging.guias.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.GuiasEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.guias.dictionary.DividaAtivaCampoLargoDictionary;
import br.com.onebyone.auto4doc.util.DateValidatorUsingDateTimeFormatter;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.model.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.model.ConvertValues.normalizeString;

@Slf4j
public class DividaAtivaCampoLargoHandler implements EntityHandler{
    @Override
    public boolean handle(List<String> content, GuiasEntity guia, AgenteEntity arrecadador, EstabelecimentoEntity estabelecimento) {
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        arrecadador.setNome("PREFEITURA MUNICIPAL DE CAMPO LARGO");
        guia.setImpostoInfo("DOCUMENTO DE ARRECADAÇÃO MUNICIPAL DE DÉBITOS INSCRITOS EM DÍVIDA ATIVA");
        String cnpjCampoLargo = "76105618000188";
        arrecadador.setId(cnpjCampoLargo);
        guia.setArrecadador(cnpjCampoLargo);
        String codigo = content.get(1).replaceAll("(\\d{11})[- ]\\d", "$1");
        guia.setCodigoNumerico(codigo.replaceAll("[\\s+]", ""));

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DividaAtivaCampoLargoDictionary.DATA_VENCIMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DividaAtivaCampoLargoDictionary.DATA_VENCIMENTO)) {
                int numberOfLines = i + 4;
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

            if (TextSimilarityComparator.findSimilarity(DividaAtivaCampoLargoDictionary.VALOR_DOCUMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DividaAtivaCampoLargoDictionary.VALOR_DOCUMENTO)) {
                if (content.get(i + 3).contains("Data Emissão")) {
                    guia.setValorDocumento(convertValueToDouble(content.get(i + 2), 2));
                    indexVisited.add(i + 2);
                    continue;
                }
                guia.setValorDocumento(convertValueToDouble(content.get(i + 3), 2));
                indexVisited.add(i + 3);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DividaAtivaCampoLargoDictionary.DATA_DOCUMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DividaAtivaCampoLargoDictionary.DATA_DOCUMENTO)) {
                int numberOfLines = i + 6;
                DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateFormat);
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (dateValidator.isValid(content.get(line))) {
                        guia.setDataDocumento(LocalDate.parse(content.get(line), dateFormat));
                        indexVisited.add(line);
                        break;
                    }
                }
                continue;
            }

            if (normalizedContent.startsWith(DividaAtivaCampoLargoDictionary.CADASTRO) && labelVisited.add(DividaAtivaCampoLargoDictionary.CADASTRO)) {
                if (content.get(i + 6).matches("^[A-Z].*")) continue;
                guia.setCadastro(content.get(i + 6));
                indexVisited.add(i + 6);
                continue;
            }

            if (normalizedContent.startsWith(DividaAtivaCampoLargoDictionary.NUMERO_GUIA) && labelVisited.add(DividaAtivaCampoLargoDictionary.NUMERO_GUIA)) {
                guia.setNumeroGuia(content.get(i - 2));
                indexVisited.add(i - 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DividaAtivaCampoLargoDictionary.VALOR_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON) {
                guia.setValorDeducoes(convertValueToDouble(content.get(i + 1), 2));
                indexVisited.add(i + 1);
                continue;
            }

            if (normalizedContent.startsWith(DividaAtivaCampoLargoDictionary.VALOR_MULTA) && labelVisited.add(DividaAtivaCampoLargoDictionary.VALOR_MULTA)) {
                guia.setValorMulta(convertValueToDouble(content.get(i + 1), 2));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DividaAtivaCampoLargoDictionary.VALOR_ACRESCIMO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DividaAtivaCampoLargoDictionary.VALOR_ACRESCIMO)) {
                guia.setValorAcrescimo(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DividaAtivaCampoLargoDictionary.VALOR_COBRADO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DividaAtivaCampoLargoDictionary.VALOR_COBRADO)) {
                if (convertValueToDouble(content.get(i + 1)) > 0) {
                    guia.setValorCobrado(convertValueToDouble(content.get(i + 1)));
                    indexVisited.add(i + 1);
                } else {
                    guia.setValorCobrado(convertValueToDouble(content.get(i + 2)));
                    indexVisited.add(i + 2);
                }
                continue;
            }

            if (normalizedContent.startsWith(DividaAtivaCampoLargoDictionary.CONTRIBUINTE_NOME) && labelVisited.add(DividaAtivaCampoLargoDictionary.CONTRIBUINTE_NOME)) {
                estabelecimento.setNome(content.get(i + 1));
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
            }
        }

        return guia.getCodigoNumerico() != null;
    }
}
