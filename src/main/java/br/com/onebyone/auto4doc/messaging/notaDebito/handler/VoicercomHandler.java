package br.com.onebyone.auto4doc.messaging.notaDebito.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.NotaDebitoEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.notaDebito.dictionary.VoicercomDictionary;
import br.com.onebyone.auto4doc.util.DateValidatorUsingDateTimeFormatter;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.model.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.model.ConvertValues.normalizeString;

@Slf4j
public class VoicercomHandler implements SupplierHandler{
    @Override
    public boolean handle(List<String> content, NotaDebitoEntity notaDebito, AgenteEntity fornecedor, EstabelecimentoEntity estabelecimento) {
        Locale brazilLocale = new Locale("pt", "BR");
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        fornecedor.setNome(content.get(1));

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (normalizedContent.startsWith(VoicercomDictionary.CNPJ) && labelVisited.add(VoicercomDictionary.CNPJ)) {
                String cnpj = getCnpj(normalizedContent);
                notaDebito.setFornecedor(cnpj);
                fornecedor.setId(cnpj);
                continue;
            }

            if (normalizedContent.startsWith(VoicercomDictionary.NUMERO) && labelVisited.add(VoicercomDictionary.NUMERO)) {
                notaDebito.setNumeroNota(normalizedContent.split(" ")[1]);
                continue;
            }

            if (normalizedContent.startsWith(VoicercomDictionary.DATA_EMISSAO) && labelVisited.add(VoicercomDictionary.DATA_EMISSAO)) {
                notaDebito.setDhEmissao(LocalDate.parse(normalizedContent.split(":")[1].trim(), dateFormat));
                continue;
            }

            if (normalizedContent.startsWith(VoicercomDictionary.CLIENTE_NOME) && labelVisited.add(VoicercomDictionary.CLIENTE_NOME)) {
                estabelecimento.setNome(normalizedContent.split(":")[1]);
                continue;
            }

            if (normalizedContent.startsWith(VoicercomDictionary.CNPJ_2)) {
                String cnpj = getCnpj(normalizedContent);
                notaDebito.setEstabelecimento(cnpj);
                estabelecimento.setId(cnpj);
                continue;
            }

            if (normalizedContent.startsWith(VoicercomDictionary.DATA_VENCIMENTO) && labelVisited.add(VoicercomDictionary.DATA_VENCIMENTO)) {
                notaDebito.setDataVencimento(LocalDate.parse(normalizedContent.split(" ")[1].trim(), dateFormat));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(VoicercomDictionary.VALOR_DOCUMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(VoicercomDictionary.VALOR_DOCUMENTO)) {
                notaDebito.setValorND(convertValueToDouble(content.get(i + 1), 2));
                indexVisited.add(i + 1);
            }
        }

        return notaDebito.getNumeroNota() != null;
    }
}
