package br.com.onebyone.auto4doc.messaging.notaCobranca.handler;

import br.com.onebyone.auto4doc.messaging.notaCobranca.dictionary.TopicoDictionary;
import br.com.onebyone.auto4doc.messaging.model.ConvertValues;
import lombok.Getter;

import java.util.Arrays;

@Getter
public enum AvailableFornecedoresNotaCobranca {
    TOPICO(TopicoDictionary.FORNECEDOR, new TopicoNotaCobrancaHandler());

    private final String token;
    private final FornecedorNotaCobrancaHandler fornecedorHandler;

    AvailableFornecedoresNotaCobranca(String token, FornecedorNotaCobrancaHandler fornecedorHandler) {
        this.token = token;
        this.fornecedorHandler = fornecedorHandler;
    }

    public static AvailableFornecedoresNotaCobranca getFornecedor(String normalizedContent) {
        return Arrays.stream(AvailableFornecedoresNotaCobranca.values())
                .filter(fornecedor -> matches(fornecedor, normalizedContent))
                .findFirst()
                .orElse(null);
    }

    private static boolean matches(AvailableFornecedoresNotaCobranca fornecedor, String normalizedContent) {
        if (normalizedContent.contains(ConvertValues.normalizeString(fornecedor.token))) {
            return true;
        }
        if (fornecedor.equals(TOPICO)) {
            return normalizedContent.contains(TopicoDictionary.ALIAS_FORNECEDOR)
                    || normalizedContent.contains(TopicoDictionary.FORNECEDOR);
        }
        return false;
    }
}
