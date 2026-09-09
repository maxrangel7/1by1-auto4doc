package br.com.onebyone.auto4doc.messaging.guias.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.GuiasEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.guias.dictionary.DramDictionary;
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
public class DramHandler implements EntityHandler{
    @Override
    public boolean handle(List<String> content, GuiasEntity guia, AgenteEntity arrecadador, EstabelecimentoEntity estabelecimento) {
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        arrecadador.setNome("Prefeitura de Belo Horizonte");
        guia.setImpostoInfo("Documento de Recolhimento e Arrecadação Municipal");
        String cnpjBH = "18715383000140";
        arrecadador.setId(cnpjBH);
        guia.setArrecadador(cnpjBH);

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (normalizedContent.contains(DramDictionary.CONTRIBUINTE_CNPJ) && labelVisited.add(DramDictionary.CONTRIBUINTE_CNPJ)) {
                String cnpj = normalizedContent.replaceAll("[^0-9]", "");
                estabelecimento.setId(cnpj);
                guia.setEstabelecimento(cnpj);
                continue;
            }

            if (normalizedContent.contains(DramDictionary.CONTRIBUINTE_CNPJ2) && labelVisited.add(DramDictionary.CONTRIBUINTE_CNPJ2)) {
                if (StringUtils.hasLength(guia.getEstabelecimento())) continue;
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
                continue;
            }

            if (normalizedContent.contains(DramDictionary.CNPJ) && labelVisited.add(DramDictionary.CNPJ)) {
                String cnpj = normalizedContent.replaceAll("[^0-9]", "");
                arrecadador.setId(cnpj);
                guia.setArrecadador(cnpj);
                continue;
            }

            if (normalizedContent.contains(DramDictionary.NUMERO_GUIA) && labelVisited.add(DramDictionary.NUMERO_GUIA)) {
                guia.setNumeroGuia(normalizedContent.replaceAll("[^0-9]", ""));
                continue;
            }

            if (normalizedContent.equals(DramDictionary.NUMERO_GUIA2) && labelVisited.add(DramDictionary.NUMERO_GUIA2)) {
                if (StringUtils.hasLength(guia.getNumeroGuia())) continue;
                guia.setNumeroGuia(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (normalizedContent.startsWith(DramDictionary.DATA_EMISSAO) && labelVisited.add(DramDictionary.DATA_EMISSAO)) {
                Pattern pattern = Pattern.compile("\\d{2}/\\d{2}/\\d{4}");
                Matcher matcher = pattern.matcher(content.get(i));

                if (matcher.find()) {
                    guia.setDataDocumento(LocalDate.parse(matcher.group(), dateFormat));
                }

                continue;
            }

            if (normalizedContent.contains(DramDictionary.DATA_VALIDADE) && labelVisited.add(DramDictionary.DATA_VALIDADE)) {
                Pattern pattern = Pattern.compile("\\d{2}/\\d{2}/\\d{4}");
                Matcher matcher = pattern.matcher(content.get(i));

                if (matcher.find()) {
                    guia.setDataVencimento(LocalDate.parse(matcher.group(), dateFormat));
                }

                continue;
            }

            if (normalizedContent.contains(DramDictionary.DATA_VALIDADE2) && labelVisited.add(DramDictionary.DATA_VALIDADE2)) {
                if (StringUtils.hasLength(String.valueOf(guia.getDataVencimento()))) continue;
                int numberOfLines = i + 6;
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

            if (normalizedContent.contains(DramDictionary.VALOR_COBRADO) && labelVisited.add(DramDictionary.VALOR_COBRADO)) {
                guia.setValorCobrado(convertValueToDouble(normalizedContent.split(":")[1], 2));
                continue;
            }

            if (normalizedContent.contains(DramDictionary.VALOR_COBRADO2) && labelVisited.add(DramDictionary.VALOR_COBRADO2)) {
                if (StringUtils.hasLength(String.valueOf(guia.getValorCobrado()))) continue;
                guia.setValorCobrado(convertValueToDouble(content.get(i + 5), 2));
                indexVisited.add(i + 5);
                continue;
            }

            if (normalizedContent.contains(DramDictionary.VALOR_MULTA) && labelVisited.add(DramDictionary.VALOR_MULTA)) {
                String[] valor = normalizedContent.split(":");
                if (valor.length > 1) {
                    guia.setValorMulta(convertValueToDouble(valor[1]));
                }
                continue;
            }

            if (normalizedContent.contains(DramDictionary.VALOR_MULTA2) && labelVisited.add(DramDictionary.VALOR_MULTA2)) {
                if (StringUtils.hasLength(String.valueOf(guia.getValorMulta()))) continue;
                guia.setValorMulta(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (normalizedContent.contains(DramDictionary.VALOR_JUROS) && labelVisited.add(DramDictionary.VALOR_JUROS)) {
                String[] valor = normalizedContent.split(":");
                if (valor.length > 1) {
                    guia.setValorJuros(convertValueToDouble(valor[1]));
                }
                continue;
            }

            if (normalizedContent.contains(DramDictionary.VALOR_JUROS2) && labelVisited.add(DramDictionary.VALOR_JUROS2)) {
                if (StringUtils.hasLength(String.valueOf(guia.getValorJuros()))) continue;
                guia.setValorJuros(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (normalizedContent.contains(DramDictionary.VALOR_DOCUMENTO) && labelVisited.add(DramDictionary.VALOR_DOCUMENTO)) {
                guia.setValorDocumento(convertValueToDouble(content.get(i + 1), 2));
                indexVisited.add(i + 1);
                continue;
            }

            if (normalizedContent.equals(DramDictionary.CONTRIBUINTE_NOME) && labelVisited.add(DramDictionary.CONTRIBUINTE_NOME)) {
                estabelecimento.setNome(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (normalizedContent.contains(DramDictionary.CODIGO) && labelVisited.add(DramDictionary.CODIGO)) {
                guia.setCodigoNumerico(content.get(i - 1).replaceAll("[^0-9]", ""));
            }
        }

        return guia.getCodigoNumerico() != null;
    }
}
