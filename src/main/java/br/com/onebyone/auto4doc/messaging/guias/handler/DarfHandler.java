package br.com.onebyone.auto4doc.messaging.guias.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.GuiasEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.guias.dictionary.DarfDictionary;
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
public class DarfHandler implements EntityHandler{
    @Override
    public boolean handle(List<String> content, GuiasEntity guia, AgenteEntity arrecadador, EstabelecimentoEntity estabelecimento) {
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        arrecadador.setNome("Receita Federal");
        guia.setImpostoInfo("Documento de Arrecadação de Receitas Federais");
        String cnpjReceita = "00394460005613";
        arrecadador.setId(cnpjReceita);
        guia.setArrecadador(cnpjReceita);

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (normalizedContent.contains(DarfDictionary.CONTRIBUINTE_CNPJ) && labelVisited.add(DarfDictionary.CONTRIBUINTE_CNPJ)) {
                int numberOfLines = i + 2;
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

            if (normalizedContent.contains(DarfDictionary.CONTRIBUINTE_NOME) && labelVisited.add(DarfDictionary.CONTRIBUINTE_NOME)) {
                estabelecimento.setNome(content.get(i + 2));
                indexVisited.add(i + 2);
                continue;
            }

            if (normalizedContent.contains(DarfDictionary.DATA_VALIDADE) && labelVisited.add(DarfDictionary.DATA_VALIDADE)) {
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

            if (normalizedContent.startsWith(DarfDictionary.DATA_EMISSAO) && labelVisited.add(DarfDictionary.DATA_EMISSAO)) {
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

            if (normalizedContent.contains(DarfDictionary.NUMERO_GUIA) && labelVisited.add(DarfDictionary.NUMERO_GUIA)) {
                guia.setNumeroGuia(content.get(i + 4));
                indexVisited.add(i + 4);
                continue;
            }

            if (normalizedContent.contains(DarfDictionary.VALOR_DOCUMENTO) && labelVisited.add(DarfDictionary.VALOR_DOCUMENTO)) {
                guia.setValorDocumento(convertValueToDouble(content.get(i + 2), 2));
                guia.setValorCobrado(convertValueToDouble(content.get(i + 2), 2));
                indexVisited.add(i + 2);
                continue;
            }

            if (normalizedContent.contains(DarfDictionary.VALOR_MULTA) && labelVisited.add(DarfDictionary.VALOR_MULTA)) {
                guia.setValorMulta(convertValueToDouble(content.get(i + 11)));
                indexVisited.add(i + 11);
                continue;
            }

            if (normalizedContent.contains(DarfDictionary.VALOR_JUROS) && labelVisited.add(DarfDictionary.VALOR_JUROS)) {
                guia.setValorJuros(convertValueToDouble(content.get(i + 11)));
                indexVisited.add(i + 11);
            }

            if (normalizedContent.contains(DarfDictionary.CODIGO) && labelVisited.add(DarfDictionary.CODIGO)) {
                String linha1 = content.get(i + 1);
                String linha2 = content.get(i + 2);
                String linha3 = content.get(i + 3);
                String linha4 = content.get(i + 4);
                String codigo = linha1 + " " + linha2 + " " + linha3 + " " + linha4;
                guia.setCodigoNumerico(codigo.replaceAll("[\\s+]", ""));
            }
        }

        return guia.getCodigoNumerico() != null;
    }
}
