package br.com.onebyone.auto4doc.messaging.notaCobranca.handler;

import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.NotaCobrancaEntity;
import br.com.onebyone.auto4doc.db.entity.NotaCobrancaItemEntity;
import br.com.onebyone.auto4doc.messaging.TextractHandlerException;
import br.com.onebyone.auto4doc.messaging.notaCobranca.dictionary.TopicoDictionary;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.IntStream;

import static br.com.onebyone.auto4doc.messaging.model.ConvertValues.normalizeString;
import static java.util.stream.Collectors.toMap;

@Slf4j
@Component
public class NotaCobrancaHandler {

    private static final String BREAK_LINE = "\n";
    private static final List<String> NOTA_COBRANCA_LABEL = List.of(
            TopicoDictionary.NOTA_COBRANCA,
            "discriminacao da cobranca"
    );

    public static Boolean handleNotaCobrancaInformation(String content,
                                                        NotaCobrancaEntity nota,
                                                        List<NotaCobrancaItemEntity> itens,
                                                        AgenteEntity fornecedor,
                                                        EstabelecimentoEntity estabelecimento) throws TextractHandlerException {
        if (StringUtils.isBlank(content)) {
            return false;
        }

        String[] linesAsArray = content.split(BREAK_LINE);
        List<String> lines = Arrays.asList(linesAsArray);

        Map<Integer, String> contentLines = IntStream
                .range(0, linesAsArray.length)
                .boxed()
                .collect(toMap(i -> i, i -> linesAsArray[i]));

        Map<Integer, String> potentialContent = contentLines
                .keySet()
                .stream()
                .filter(key -> {
                    String toFilter = normalizeString(contentLines.get(key));
                    return NOTA_COBRANCA_LABEL.stream().anyMatch(toFilter::contains);
                })
                .collect(toMap(
                        Function.identity(),
                        index -> normalizeString(contentLines.get(index)),
                        (e1, e2) -> e1,
                        LinkedHashMap::new
                ));

        String normalizedContent = normalizeString(content);

        if (potentialContent.isEmpty()) {
            log.warn("Nota Cobranca OCR: documento sem linhas candidatas. Trecho normalizado: {}",
                    StringUtils.abbreviate(normalizedContent, 500));
            return false;
        }

        log.info("Nota Cobranca OCR: linhas candidatas={}", potentialContent.values());

        AvailableFornecedoresNotaCobranca availableFornecedor = AvailableFornecedoresNotaCobranca.getFornecedor(normalizedContent);
        if (availableFornecedor == null) {
            log.warn("Nota Cobranca OCR: fornecedor desconhecido. Linhas candidatas={}, trecho={}",
                    potentialContent.values(),
                    StringUtils.abbreviate(normalizedContent, 800));
            return false;
        }

        log.info("Nota Cobranca OCR: fornecedor identificado={}", availableFornecedor.name());

        List<NotaCobrancaItemEntity> extractedItens = new ArrayList<>();
        boolean completa = availableFornecedor
                .getFornecedorHandler()
                .handle(lines, nota, extractedItens, fornecedor, estabelecimento);

        itens.clear();
        itens.addAll(extractedItens);

        logEntidadesRecuperadas(availableFornecedor.name(), nota, fornecedor, estabelecimento, completa, itens.size());
        return completa;
    }

    static void logEntidadesRecuperadas(String fornecedorDetectado,
                                        NotaCobrancaEntity nota,
                                        AgenteEntity fornecedor,
                                        EstabelecimentoEntity estabelecimento,
                                        boolean completa,
                                        int qtdItens) {
        log.warn("Nota Cobranca OCR [{}] fornecedorDetectado={} | agente[id={}, nome={}] | estabelecimento[id={}, nome={}] | nota[fornecedor={}, numero={}, emissao={}, vencimento={}, cliente={}, valor={}, itens={}]",
                completa ? "completa" : "incompleta/desconhecida",
                fornecedorDetectado,
                fornecedor.getId(),
                fornecedor.getNome(),
                estabelecimento.getId(),
                estabelecimento.getNome(),
                nota.getFornecedor(),
                nota.getNumeroNota(),
                nota.getDataEmissao(),
                nota.getDataVencimento(),
                nota.getEstabelecimento(),
                nota.getValorTotal(),
                qtdItens);
    }
}
