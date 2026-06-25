package br.com.onebyone.auto4doc.messaging.fatura.handler;

import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.FaturaEntity;
import br.com.onebyone.auto4doc.messaging.TextractHandlerException;
import br.com.onebyone.auto4doc.messaging.model.CommonDictionary;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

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
public class FaturaHandler {

    private static final String BREAK_LINE = "\n";

    public static Boolean handleFaturaInformation(String content,
                                                  FaturaEntity fatura,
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
                    return CommonDictionary.FATURA_FORNECEDOR_LABEL.stream().anyMatch(toFilter::contains);
                })
                .collect(toMap(
                        Function.identity(),
                        index -> normalizeString(contentLines.get(index)),
                        (e1, e2) -> e1,
                        LinkedHashMap::new
                ));

        String normalizedContent = normalizeString(content);

        if (potentialContent.isEmpty()) {
            log.warn("Fatura OCR: documento sem linhas candidatas. Trecho normalizado: {}",
                    StringUtils.abbreviate(normalizedContent, 500));
            return false;
        }

        log.info("Fatura OCR: linhas candidatas={}", potentialContent.values());

        AvailableFornecedores availableFornecedor = AvailableFornecedores.getFornecedor(normalizedContent);
        if (availableFornecedor == null) {
            log.warn("Fatura OCR: fornecedor desconhecido. Linhas candidatas={}, trecho={}",
                    potentialContent.values(),
                    StringUtils.abbreviate(normalizedContent, 800));
            return false;
        }

        log.info("Fatura OCR: fornecedor identificado={}", availableFornecedor.name());

        boolean completa = availableFornecedor
                .getFornecedorHandler()
                .handle(lines, fatura, fornecedor, estabelecimento);

        logEntidadesRecuperadas(availableFornecedor.name(), fatura, fornecedor, estabelecimento, completa);
        return completa;
    }

    static void logEntidadesRecuperadas(String fornecedorDetectado,
                                       FaturaEntity fatura,
                                       AgenteEntity fornecedor,
                                       EstabelecimentoEntity estabelecimento,
                                       boolean completa) {
        log.warn("Fatura OCR [{}] fornecedorDetectado={} | agente[id={}, nome={}] | estabelecimento[id={}, nome={}] | fatura[fornecedor={}, numero={}, emissao={}, vencimento={}, cliente={}, valor={}, valorBruto={}, desconto={}]",
                completa ? "completa" : "incompleta/desconhecida",
                fornecedorDetectado,
                fornecedor.getId(),
                fornecedor.getNome(),
                estabelecimento.getId(),
                estabelecimento.getNome(),
                fatura.getFornecedor(),
                fatura.getNumeroFatura(),
                fatura.getDataEmissao(),
                fatura.getDataVencimento(),
                fatura.getEstabelecimento(),
                fatura.getValorTotal(),
                fatura.getValorBruto(),
                fatura.getDesconto());
    }
}
