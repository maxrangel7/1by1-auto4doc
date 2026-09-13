package br.com.onebyone.auto4doc.messaging.guias.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.GuiasEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.guias.dictionary.IssPiracicabaDictionary;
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
public class IssPiracicabaHandler implements EntityHandler{
    @Override
    public boolean handle(List<String> content, GuiasEntity guia, AgenteEntity arrecadador, EstabelecimentoEntity estabelecimento) {
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        arrecadador.setNome("PREFEITURA DO MUNICÍPIO DE PIRACICABA");
        guia.setImpostoInfo("Documento de Arrecadação do Imposto Sobre Serviços");
        String cnpjReceita = "46341038000129";
        arrecadador.setId(cnpjReceita);
        guia.setArrecadador(cnpjReceita);

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (normalizedContent.contains(IssPiracicabaDictionary.CONTRIBUINTE_CNPJ) && labelVisited.add(IssPiracicabaDictionary.CONTRIBUINTE_CNPJ)) {
                String cnpj = normalizedContent.replaceAll("[^0-9]", "");
                estabelecimento.setId(cnpj);
                guia.setEstabelecimento(cnpj);
                continue;
            }

            if (normalizedContent.contains(IssPiracicabaDictionary.CONTRIBUINTE_CNPJ2) && labelVisited.add(IssPiracicabaDictionary.CONTRIBUINTE_CNPJ2)) {
                if (StringUtils.hasLength(guia.getEstabelecimento())) continue;
                String cnpj = normalizedContent.replaceAll("[^0-9]", "");
                estabelecimento.setId(cnpj);
                guia.setEstabelecimento(cnpj);
                continue;
            }

            if (normalizedContent.contains(IssPiracicabaDictionary.CNPJ) && labelVisited.add(IssPiracicabaDictionary.CNPJ)) {
                String cnpj = normalizedContent.replaceAll("[^0-9]", "");
                arrecadador.setId(cnpj);
                guia.setArrecadador(cnpj);
                continue;
            }

            if (normalizedContent.contains(IssPiracicabaDictionary.NUMERO_GUIA2) && labelVisited.add(IssPiracicabaDictionary.NUMERO_GUIA2)) {
                guia.setNumeroGuia(normalizedContent.replaceAll("[^0-9]", ""));
                continue;
            }

            if (normalizedContent.equals(IssPiracicabaDictionary.NUMERO_GUIA) && labelVisited.add(IssPiracicabaDictionary.NUMERO_GUIA)) {
                if (StringUtils.hasLength(guia.getNumeroGuia())) continue;
                guia.setNumeroGuia(content.get(i + 3));
                indexVisited.add(i + 3);
                continue;
            }

            if (normalizedContent.startsWith(IssPiracicabaDictionary.DATA_EMISSAO) && labelVisited.add(IssPiracicabaDictionary.DATA_EMISSAO)) {
                Pattern pattern = Pattern.compile("\\d{2}/\\d{2}/\\d{4}");
                Matcher matcher = pattern.matcher(content.get(i));

                if (matcher.find()) {
                    guia.setDataDocumento(LocalDate.parse(matcher.group(), dateFormat));
                }

                continue;
            }

            if (normalizedContent.startsWith(IssPiracicabaDictionary.DATA_EMISSAO2) && labelVisited.add(IssPiracicabaDictionary.DATA_EMISSAO2)) {
                if (StringUtils.hasLength(String.valueOf(guia.getDataDocumento()))) continue;
                DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateFormat);
                if (dateValidator.isValid(content.get(i + 11))) {
                    guia.setDataDocumento(LocalDate.parse(content.get(i + 11), dateFormat));
                    indexVisited.add(i + 11);
                }
                continue;
            }

            if (normalizedContent.contains(IssPiracicabaDictionary.DATA_VALIDADE) && labelVisited.add(IssPiracicabaDictionary.DATA_VALIDADE)) {
                Pattern pattern = Pattern.compile("\\d{2}/\\d{2}/\\d{4}");
                Matcher matcher = pattern.matcher(content.get(i));

                if (matcher.find()) {
                    guia.setDataVencimento(LocalDate.parse(matcher.group(), dateFormat));
                }

                continue;
            }

            if (normalizedContent.contains(IssPiracicabaDictionary.DATA_VALIDADE2) && labelVisited.add(IssPiracicabaDictionary.DATA_VALIDADE2)) {
                if (StringUtils.hasLength(String.valueOf(guia.getDataVencimento()))) continue;
                DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateFormat);
                if (dateValidator.isValid(content.get(i + 6))) {
                    guia.setDataVencimento(LocalDate.parse(content.get(i + 6), dateFormat));
                    indexVisited.add(i + 6);
                }
                continue;
            }

            if (normalizedContent.contains(IssPiracicabaDictionary.VALOR_COBRADO) && labelVisited.add(IssPiracicabaDictionary.VALOR_COBRADO)) {
                guia.setValorCobrado(convertValueToDouble(normalizedContent.split(":")[1], 2));
                continue;
            }

            if (normalizedContent.contains(IssPiracicabaDictionary.VALOR_COBRADO2) && labelVisited.add(IssPiracicabaDictionary.VALOR_COBRADO2)) {
                if (StringUtils.hasLength(String.valueOf(guia.getValorCobrado()))) continue;
                guia.setValorCobrado(convertValueToDouble(content.get(i + 1), 2));
                indexVisited.add(i + 1);
                continue;
            }

            if (normalizedContent.contains(IssPiracicabaDictionary.VALOR_MULTA) && labelVisited.add(IssPiracicabaDictionary.VALOR_MULTA)) {
                guia.setValorMulta(convertValueToDouble(normalizedContent.split(":")[1]));
                continue;
            }

            if (normalizedContent.contains(IssPiracicabaDictionary.VALOR_MULTA2) && labelVisited.add(IssPiracicabaDictionary.VALOR_MULTA2)) {
                String linha1 = content.get(i + 2);
                String linha2 = content.get(i + 3);
                String linha3 = content.get(i + 4);
                String linha4 = content.get(i + 5);
                String codigo = linha1 + " " + linha2 + " " + linha3 + " " + linha4;
                guia.setCodigoNumerico(codigo.replaceAll("[^0-9]", ""));
                if (StringUtils.hasLength(String.valueOf(guia.getValorMulta()))) continue;
                guia.setValorMulta(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (normalizedContent.contains(IssPiracicabaDictionary.VALOR_JUROS) && labelVisited.add(IssPiracicabaDictionary.VALOR_JUROS)) {
                guia.setValorJuros(convertValueToDouble(normalizedContent.split(":")[1]));
                continue;
            }

            if (normalizedContent.contains(IssPiracicabaDictionary.VALOR_JUROS2) && labelVisited.add(IssPiracicabaDictionary.VALOR_JUROS2)) {
                if (StringUtils.hasLength(String.valueOf(guia.getValorJuros()))) continue;
                guia.setValorJuros(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (normalizedContent.contains(IssPiracicabaDictionary.VALOR_DOCUMENTO) && labelVisited.add(IssPiracicabaDictionary.VALOR_DOCUMENTO)) {
                guia.setValorDocumento(convertValueToDouble(content.get(i + 6), 2));
                indexVisited.add(i + 6);
                continue;
            }

            if (normalizedContent.equals(IssPiracicabaDictionary.CONTRIBUINTE_NOME) && labelVisited.add(IssPiracicabaDictionary.CONTRIBUINTE_NOME)) {
                estabelecimento.setNome(content.get(i + 2));
                indexVisited.add(i + 2);
            }
        }

        return guia.getCodigoNumerico() != null;
    }
}
