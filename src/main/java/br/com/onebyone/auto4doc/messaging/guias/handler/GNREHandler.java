package br.com.onebyone.auto4doc.messaging.guias.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.GuiasEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.guias.dictionary.GNREDictionary;
import br.com.onebyone.auto4doc.util.DateValidatorUsingDateTimeFormatter;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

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
public class GNREHandler implements EntityHandler{
    @Override
    public boolean handle(List<String> content, GuiasEntity guia, AgenteEntity arrecadador, EstabelecimentoEntity estabelecimento) {
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        arrecadador.setNome("Secretária de Estado da Fazenda");
        guia.setImpostoInfo("Guia Nacional de Recolhimento de Tributos Estaduais - GNRE");
        String cnpjSefaz = "05054903000179";
        arrecadador.setId(cnpjSefaz);
        guia.setArrecadador(cnpjSefaz);
        estabelecimento.setId("61064911000177");
        guia.setEstabelecimento("61064911000177");

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (normalizedContent.contains(GNREDictionary.CONTRIBUINTE_CNPJ) && labelVisited.add(GNREDictionary.CONTRIBUINTE_CNPJ)) {
                String cnpj = normalizedContent.replaceAll("[^0-9]", "");
                estabelecimento.setId(cnpj);
                guia.setEstabelecimento(cnpj);
                continue;
            }

            if (normalizedContent.contains(GNREDictionary.NUMERO_GUIA) && labelVisited.add(GNREDictionary.NUMERO_GUIA)) {
                guia.setNumeroGuia(normalizedContent.split(":")[1].trim());
                continue;
            }

            if (normalizedContent.contains(GNREDictionary.NUMERO_GUIA2) && labelVisited.add(GNREDictionary.NUMERO_GUIA2)) {
                if (StringUtils.hasLength(guia.getNumeroGuia())) continue;
                guia.setNumeroGuia(content.get(i + 3));
                indexVisited.add(i + 3);
                continue;
            }

            if (normalizedContent.contains(GNREDictionary.CONTRIBUINTE_NOME) && labelVisited.add(GNREDictionary.CONTRIBUINTE_NOME)) {
                estabelecimento.setNome(content.get(i + 3));
                indexVisited.add(i + 3);
                continue;
            }

            if (normalizedContent.contains(GNREDictionary.DATA_VALIDADE) && labelVisited.add(GNREDictionary.DATA_VALIDADE)) {
                int numberOfLines = i + 3;
                DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateFormat);
                String data = normalizedContent.split(":")[1].trim();
                if (dateValidator.isValid(data)) {
                    guia.setDataVencimento(LocalDate.parse(data, dateFormat));
                    continue;
                }
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (dateValidator.isValid(content.get(line))) {
                        guia.setDataVencimento(LocalDate.parse(content.get(line), dateFormat));
                        indexVisited.add(line);
                        break;
                    }
                }
                continue;
            }

            if (normalizedContent.startsWith(GNREDictionary.DATA_EMISSAO) && labelVisited.add(GNREDictionary.DATA_EMISSAO)) {
                Pattern pattern = Pattern.compile("\\d{2}/\\d{2}/\\d{4}");
                Matcher matcher = pattern.matcher(content.get(i));

                if (matcher.find()) {
                    guia.setDataDocumento(LocalDate.parse(matcher.group(), dateFormat));
                }

                continue;
            }

            if (normalizedContent.contains(GNREDictionary.VALOR_DOCUMENTO) && labelVisited.add(GNREDictionary.VALOR_DOCUMENTO)) {
                guia.setValorDocumento(convertValueToDouble(content.get(i + 2), 2));
                indexVisited.add(i + 2);
                continue;
            }

            if (normalizedContent.contains(GNREDictionary.VALOR_COBRADO) && labelVisited.add(GNREDictionary.VALOR_COBRADO)) {
                guia.setValorCobrado(convertValueToDouble(content.get(i + 4), 2));
                indexVisited.add(i + 4);
                continue;
            }

            if (normalizedContent.contains(GNREDictionary.VALOR_MULTA) && labelVisited.add(GNREDictionary.VALOR_MULTA)) {
                guia.setValorMulta(convertValueToDouble(content.get(i + 2)));
                indexVisited.add(i + 2);
                continue;
            }

            if (normalizedContent.contains(GNREDictionary.VALOR_JUROS) && labelVisited.add(GNREDictionary.VALOR_JUROS)) {
                guia.setValorJuros(convertValueToDouble(content.get(i + 3)));
                indexVisited.add(i + 3);
                continue;
            }

            if (normalizedContent.contains(GNREDictionary.CODIGO) && labelVisited.add(GNREDictionary.CODIGO)) {
                guia.setCodigoNumerico(content.get(i + 3).replaceAll("[\\s+]", ""));
            }
        }

        return guia.getCodigoNumerico() != null;
    }
}
