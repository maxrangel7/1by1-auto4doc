package br.com.onebyone.auto4doc.messaging.guias.handler;

import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.GuiasEntity;
import br.com.onebyone.auto4doc.messaging.guias.dictionary.IssqnTaxasCampoLargoDictionary;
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
public class IssqnTaxasCampoLargoHandler implements EntityHandler{
    @Override
    public boolean handle(List<String> content, GuiasEntity guia, AgenteEntity arrecadador, EstabelecimentoEntity estabelecimento) {
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        arrecadador.setNome("PREFEITURA MUNICIPAL DE CAMPO LARGO");
        guia.setImpostoInfo("DOCUMENTO DE ARRECADAÇÃO DE FISCALIZAÇÃO DE ISSQN E TAXAS");
        String cnpjCampoLargo = "76105618000188";
        arrecadador.setId(cnpjCampoLargo);
        guia.setArrecadador(cnpjCampoLargo);
        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (normalizedContent.startsWith(IssqnTaxasCampoLargoDictionary.CONTRIBUINTE_NOME) && labelVisited.add(IssqnTaxasCampoLargoDictionary.CONTRIBUINTE_NOME)) {
                estabelecimento.setNome(content.get(i + 3));
                int numberOfLines = i + 4;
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

            if (TextSimilarityComparator.findSimilarity(IssqnTaxasCampoLargoDictionary.DATA_DOCUMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(IssqnTaxasCampoLargoDictionary.DATA_DOCUMENTO)) {
                int numberOfLines = i + 4;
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

            if (TextSimilarityComparator.findSimilarity(IssqnTaxasCampoLargoDictionary.DATA_VENCIMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(IssqnTaxasCampoLargoDictionary.DATA_VENCIMENTO)) {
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

            if (normalizedContent.startsWith(IssqnTaxasCampoLargoDictionary.CADASTRO) && labelVisited.add(IssqnTaxasCampoLargoDictionary.CADASTRO)) {
                if (content.get(i + 4).matches("^[A-Z].*")) {
                    guia.setCadastro(content.get(i + 5));
                    guia.setNumeroGuia(content.get(i + 6));
                    indexVisited.add(i + 5);
                    continue;
                }
                guia.setCadastro(content.get(i + 4));
                guia.setNumeroGuia(content.get(i + 5));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(IssqnTaxasCampoLargoDictionary.VALOR_DOCUMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(IssqnTaxasCampoLargoDictionary.VALOR_DOCUMENTO)) {
                guia.setValorDocumento(convertValueToDouble(content.get(i + 6), 2));
                indexVisited.add(i + 6);
                continue;
            }

            if (normalizedContent.startsWith(IssqnTaxasCampoLargoDictionary.VALOR_MULTA) && labelVisited.add(IssqnTaxasCampoLargoDictionary.VALOR_MULTA)) {
                guia.setValorMulta(convertValueToDouble(content.get(i + 6), 2));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(IssqnTaxasCampoLargoDictionary.VALOR_ACRESCIMO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(IssqnTaxasCampoLargoDictionary.VALOR_ACRESCIMO)) {
                guia.setValorAcrescimo(convertValueToDouble(content.get(i + 6), 2));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(IssqnTaxasCampoLargoDictionary.VALOR_COBRADO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(IssqnTaxasCampoLargoDictionary.VALOR_COBRADO)) {
                guia.setValorCobrado(convertValueToDouble(content.get(i + 6), 2));
                indexVisited.add(i + 6);
                continue;
            }

            if (normalizedContent.contains(IssqnTaxasCampoLargoDictionary.CODIGO_NUMERICO) && labelVisited.add(IssqnTaxasCampoLargoDictionary.CODIGO_NUMERICO)) {
                String codigo = normalizedContent.replaceAll("\\D", "");
                guia.setCodigoNumerico(codigo.substring(4));
            }
        }

        return guia.getCodigoNumerico() != null;
    }
}
