package br.com.onebyone.auto4doc.messaging.guias.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.GuiasEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.guias.dictionary.DamspDictionary;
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
public class DamspHandler implements EntityHandler{
    @Override
    public boolean handle(List<String> content, GuiasEntity guia, AgenteEntity arrecadador, EstabelecimentoEntity estabelecimento) {
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        arrecadador.setNome("Prefeitura do Município de São Paulo");
        guia.setImpostoInfo("Documento de Arrecadação do Município de São Paulo");
        String cnpjSP = "46395000000139";
        arrecadador.setId(cnpjSP);
        guia.setArrecadador(cnpjSP);

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (normalizedContent.contains(DamspDictionary.CONTRIBUINTE_CNPJ) && labelVisited.add(DamspDictionary.CONTRIBUINTE_CNPJ)) {
                String cnpj = normalizedContent.replaceAll("[^0-9]", "");
                estabelecimento.setId(cnpj);
                guia.setEstabelecimento(cnpj);
                continue;
            }

            if (normalizedContent.contains(DamspDictionary.CONTRIBUINTE_CNPJ2) && labelVisited.add(DamspDictionary.CONTRIBUINTE_CNPJ2)) {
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

            if (normalizedContent.contains(DamspDictionary.CNPJ) && labelVisited.add(DamspDictionary.CNPJ)) {
                String cnpj = normalizedContent.replaceAll("[^0-9]", "");
                arrecadador.setId(cnpj);
                guia.setArrecadador(cnpj);
                continue;
            }

            if (normalizedContent.contains(DamspDictionary.NUMERO_GUIA) && labelVisited.add(DamspDictionary.NUMERO_GUIA)) {
                guia.setNumeroGuia(normalizedContent.replaceAll("[^0-9]", ""));
                continue;
            }

            if (normalizedContent.equals(DamspDictionary.NUMERO_GUIA2) && labelVisited.add(DamspDictionary.NUMERO_GUIA2)) {
                if (StringUtils.hasLength(guia.getNumeroGuia())) continue;
                guia.setNumeroGuia(normalizedContent.split("no.")[1].trim());
                continue;
            }

            if (normalizedContent.startsWith(DamspDictionary.DATA_EMISSAO) && labelVisited.add(DamspDictionary.DATA_EMISSAO)) {
                Pattern pattern = Pattern.compile("\\d{2}/\\d{2}/\\d{4}");
                Matcher matcher = pattern.matcher(content.get(i));

                if (matcher.find()) {
                    guia.setDataDocumento(LocalDate.parse(matcher.group(), dateFormat));
                }

                continue;
            }

            if (normalizedContent.contains(DamspDictionary.DATA_VALIDADE) && labelVisited.add(DamspDictionary.DATA_VALIDADE)) {
                Pattern pattern = Pattern.compile("\\d{2}/\\d{2}/\\d{4}");
                Matcher matcher = pattern.matcher(content.get(i));

                if (matcher.find()) {
                    guia.setDataVencimento(LocalDate.parse(matcher.group(), dateFormat));
                }

                continue;
            }

            if (normalizedContent.contains(DamspDictionary.DATA_VALIDADE2) && labelVisited.add(DamspDictionary.DATA_VALIDADE2)) {
                if (StringUtils.hasLength(String.valueOf(guia.getDataVencimento()))) continue;
                DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateFormat);
                if (dateValidator.isValid(content.get(i + 2))) {
                    guia.setDataVencimento(LocalDate.parse(content.get(i + 2), dateFormat));
                    indexVisited.add(i + 2);
                }
                continue;
            }

            if (normalizedContent.contains(DamspDictionary.VALOR_COBRADO) && labelVisited.add(DamspDictionary.VALOR_COBRADO)) {
                guia.setValorCobrado(convertValueToDouble(normalizedContent.split(":")[1], 2));
                continue;
            }

            if (normalizedContent.contains(DamspDictionary.VALOR_COBRADO2) && labelVisited.add(DamspDictionary.VALOR_COBRADO2)) {
                if (StringUtils.hasLength(String.valueOf(guia.getValorCobrado()))) continue;
                guia.setValorCobrado(convertValueToDouble(content.get(i + 1), 2));
                indexVisited.add(i + 1);
                continue;
            }

            if (normalizedContent.contains(DamspDictionary.VALOR_MULTA) && labelVisited.add(DamspDictionary.VALOR_MULTA)) {
                guia.setValorMulta(convertValueToDouble(normalizedContent.split(":")[1]));
                continue;
            }

            if (normalizedContent.contains(DamspDictionary.VALOR_MULTA2) && labelVisited.add(DamspDictionary.VALOR_MULTA2)) {
                String linha1 = content.get(i + 2);
                String linha2 = content.get(i + 3);
                String linha3 = content.get(i + 4);
                String linha4 = content.get(i + 5);
                String codigo = linha1 + " " + linha2 + " " + linha3 + " " + linha4;
                guia.setCodigoNumerico(codigo.replaceAll("[^0-9]", ""));
                if (StringUtils.hasLength(String.valueOf(guia.getValorMulta()))) continue;
                guia.setValorMulta(convertValueToDouble(content.get(i + 2)));
                indexVisited.add(i + 2);
                continue;
            }

            if (normalizedContent.contains(DamspDictionary.VALOR_JUROS) && labelVisited.add(DamspDictionary.VALOR_JUROS)) {
                guia.setValorJuros(convertValueToDouble(normalizedContent.split(":")[1]));
                continue;
            }

            if (normalizedContent.contains(DamspDictionary.VALOR_JUROS2) && labelVisited.add(DamspDictionary.VALOR_JUROS2)) {
                if (StringUtils.hasLength(String.valueOf(guia.getValorJuros()))) continue;
                guia.setValorJuros(convertValueToDouble(content.get(i + 2)));
                indexVisited.add(i + 2);
                continue;
            }

            if (normalizedContent.contains(DamspDictionary.VALOR_DOCUMENTO) && labelVisited.add(DamspDictionary.VALOR_DOCUMENTO)) {
                guia.setValorDocumento(convertValueToDouble(content.get(i + 4), 2));
                indexVisited.add(i + 4);
                continue;
            }

            if (normalizedContent.equals(DamspDictionary.CONTRIBUINTE_NOME) && labelVisited.add(DamspDictionary.CONTRIBUINTE_NOME)) {
                estabelecimento.setNome(content.get(i + 2));
                indexVisited.add(i + 2);
                continue;
            }

            if (normalizedContent.contains(DamspDictionary.CODIGO) && labelVisited.add(DamspDictionary.CODIGO)) {
                guia.setCodigoNumerico(content.get(i - 1).replaceAll("[^0-9]", ""));
            }
        }

        return guia.getCodigoNumerico() != null;
    }
}
