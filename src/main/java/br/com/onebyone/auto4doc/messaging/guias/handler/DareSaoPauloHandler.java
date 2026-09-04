package br.com.onebyone.auto4doc.messaging.guias.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.GuiasEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.guias.dictionary.DareSaoPauloDictionary;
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
public class DareSaoPauloHandler implements EntityHandler{
    @Override
    public boolean handle(List<String> content, GuiasEntity guia, AgenteEntity arrecadador, EstabelecimentoEntity estabelecimento) {
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        arrecadador.setNome("Secretaria da Fazenda e Planejamento do Estado de São Paulo (Sefaz-SP)");
        guia.setImpostoInfo("Documento de Arrecadação de Receitas Estaduais");
        String cnpjSefaz = "46377222000129";
        arrecadador.setId(cnpjSefaz);
        guia.setArrecadador(cnpjSefaz);
        String codigo = content.get(0).replaceAll("(\\d{11})[- ]\\d", "$1");
        guia.setCodigoNumerico(codigo.replaceAll("[\\s+]", ""));

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (normalizedContent.contains(DareSaoPauloDictionary.CONTRIBUINTE_NOME) && labelVisited.add(DareSaoPauloDictionary.CONTRIBUINTE_NOME)) {
                estabelecimento.setNome(content.get(i + 2));
                indexVisited.add(i + 2);
                continue;
            }

            if (normalizedContent.contains(DareSaoPauloDictionary.DATA_VALIDADE) && labelVisited.add(DareSaoPauloDictionary.DATA_VALIDADE)) {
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

            if (normalizedContent.contains(DareSaoPauloDictionary.VALOR_DOCUMENTO) && labelVisited.add(DareSaoPauloDictionary.VALOR_DOCUMENTO)) {
                if (guia.getValorDocumento() > 0) continue;
                if (content.get(i + 3).contains("CNPJ")) {
                    guia.setValorDocumento(convertValueToDouble(content.get(i + 2), 2));
                    guia.setValorCobrado(convertValueToDouble(content.get(i + 2), 2));
                    indexVisited.add(i + 2);
                } else {
                    guia.setValorDocumento(convertValueToDouble(content.get(i + 3), 2));
                    guia.setValorCobrado(convertValueToDouble(content.get(i + 3), 2));
                    indexVisited.add(i + 3);
                }
                continue;
            }

            if (normalizedContent.contains(DareSaoPauloDictionary.NUMERO_GUIA) && labelVisited.add(DareSaoPauloDictionary.NUMERO_GUIA)) {
                guia.setNumeroGuia(content.get(i + 3));
                indexVisited.add(i + 3);
                continue;
            }

            if (normalizedContent.startsWith(DareSaoPauloDictionary.DATA_EMISSAO) && labelVisited.add(DareSaoPauloDictionary.DATA_EMISSAO)) {
                Pattern pattern = Pattern.compile("\\d{2}/\\d{2}/\\d{4}");
                Matcher matcher = pattern.matcher(content.get(i));

                if (matcher.find()) {
                    guia.setDataDocumento(LocalDate.parse(matcher.group(), dateFormat));
                }

                continue;
            }

            if (normalizedContent.contains(DareSaoPauloDictionary.VALOR_RECEITA) && labelVisited.add(DareSaoPauloDictionary.VALOR_RECEITA)) {
                if (content.get(i + 7).contains("Endereço")) {
                    guia.setValorReceita(convertValueToDouble(content.get(i + 8), 2));
                    indexVisited.add(i + 8);
                } else {
                    guia.setValorReceita(convertValueToDouble(content.get(i + 7), 2));
                    indexVisited.add(i + 7);
                }
                continue;
            }

            if (normalizedContent.contains(DareSaoPauloDictionary.CONTRIBUINTE_CNPJ) && labelVisited.add(DareSaoPauloDictionary.CONTRIBUINTE_CNPJ)) {
                int numberOfLines = i + 3;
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

            if (normalizedContent.contains(DareSaoPauloDictionary.VALOR_MULTA) && labelVisited.add(DareSaoPauloDictionary.VALOR_MULTA)) {
                guia.setValorMulta(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (normalizedContent.contains(DareSaoPauloDictionary.VALOR_JUROS) && labelVisited.add(DareSaoPauloDictionary.VALOR_JUROS)) {
                guia.setValorJuros(convertValueToDouble(content.get(i + 9)));
                indexVisited.add(i + 9);
            }
        }

        return guia.getCodigoNumerico() != null;
    }
}
