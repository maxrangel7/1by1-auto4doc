package br.com.onebyone.auto4doc.messaging.guias.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.GuiasEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.guias.dictionary.GuiaRecolhimentoParanaDictionary;
import br.com.onebyone.auto4doc.util.DateValidatorUsingDateTimeFormatter;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static br.com.onebyone.auto4doc.messaging.model.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.model.ConvertValues.normalizeString;

@Slf4j
public class GuiaRecolhimentoParanaHandler implements EntityHandler{
    @Override
    public boolean handle(List<String> content, GuiasEntity guia, AgenteEntity arrecadador, EstabelecimentoEntity estabelecimento) {
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        arrecadador.setNome("Secretaria de Estado da Fazenda (SEFA/PR)");
        guia.setImpostoInfo("Regime Mensal de Apuração - EFD/ICMS, GIA-ST ou DeSTDA");
        String cnpjCampoLargo = "76416890000189";
        arrecadador.setId(cnpjCampoLargo);
        guia.setArrecadador(cnpjCampoLargo);
        String codigo = content.get(0).replaceAll("(\\d{11})[- ]\\d", "$1");
        guia.setCodigoNumerico(codigo.replaceAll("[\\s+]", ""));

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (normalizedContent.startsWith(GuiaRecolhimentoParanaDictionary.NUMERO_GUIA) && labelVisited.add(GuiaRecolhimentoParanaDictionary.NUMERO_GUIA)) {
                guia.setNumeroGuia(normalizedContent.split(":")[1].trim());
                continue;
            }

            if (normalizedContent.contains(GuiaRecolhimentoParanaDictionary.CONTRIBUINTE_NOME) && labelVisited.add(GuiaRecolhimentoParanaDictionary.CONTRIBUINTE_NOME)) {
                estabelecimento.setNome(content.get(i + 2));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(GuiaRecolhimentoParanaDictionary.DATA_VALIDADE, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(GuiaRecolhimentoParanaDictionary.DATA_VALIDADE)) {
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

            if (normalizedContent.startsWith(GuiaRecolhimentoParanaDictionary.DATA_EMISSAO) && labelVisited.add(GuiaRecolhimentoParanaDictionary.DATA_EMISSAO)) {

                Pattern pattern = Pattern.compile("\\d{2}/\\d{2}/\\d{4}");
                Matcher matcher = pattern.matcher(content.get(i));

                if (matcher.find()) {
                    guia.setDataDocumento(LocalDate.parse(matcher.group(), dateFormat));
                }

                continue;
            }

            if (normalizedContent.startsWith(GuiaRecolhimentoParanaDictionary.CONTRIBUINTE_CNPJ) && labelVisited.add(GuiaRecolhimentoParanaDictionary.CONTRIBUINTE_CNPJ)) {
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

            if (TextSimilarityComparator.findSimilarity(GuiaRecolhimentoParanaDictionary.VALOR_DOCUMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(GuiaRecolhimentoParanaDictionary.VALOR_DOCUMENTO)) {
                guia.setValorDocumento(convertValueToDouble(content.get(i + 4), 2));
                guia.setValorCobrado(convertValueToDouble(content.get(i + 4), 2));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(GuiaRecolhimentoParanaDictionary.VALOR_RECEITA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(GuiaRecolhimentoParanaDictionary.VALOR_RECEITA)) {
                guia.setValorReceita(convertValueToDouble(content.get(i + 4), 2));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(GuiaRecolhimentoParanaDictionary.VALOR_MULTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(GuiaRecolhimentoParanaDictionary.VALOR_MULTA)) {
                guia.setValorMulta(convertValueToDouble(content.get(i + 2)));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(GuiaRecolhimentoParanaDictionary.VALOR_ACRESCIMO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(GuiaRecolhimentoParanaDictionary.VALOR_ACRESCIMO)) {
                guia.setValorAcrescimo(convertValueToDouble(content.get(i + 3)));
                indexVisited.add(i + 3);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(GuiaRecolhimentoParanaDictionary.VALOR_JUROS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(GuiaRecolhimentoParanaDictionary.VALOR_JUROS)) {
                guia.setValorJuros(convertValueToDouble(content.get(i + 3)));
                indexVisited.add(i + 3);
            }
        }

        return guia.getCodigoNumerico() != null;
    }
}
