package br.com.onebyone.auto4doc.messaging.fatura.handler;

import br.com.onebyone.auto4doc.messaging.fatura.dictionary.AtrholDictionary;
import br.com.onebyone.auto4doc.messaging.fatura.dictionary.DhlDictionary;
import br.com.onebyone.auto4doc.messaging.model.ConvertValues;
import lombok.Getter;

import java.util.Arrays;

@Getter
public enum AvailableFornecedores {
    DHL(DhlDictionary.FORNECEDOR, new DhlFaturaHandler()),
    ATRHOL(AtrholDictionary.FORNECEDOR, new AtrholFaturaHandler());

    private final String token;
    private final FornecedorHandler fornecedorHandler;

    AvailableFornecedores(String token, FornecedorHandler fornecedorHandler) {
        this.token = token;
        this.fornecedorHandler = fornecedorHandler;
    }

    public static AvailableFornecedores getFornecedor(String normalizedContent) {
        return Arrays.stream(AvailableFornecedores.values())
                .filter(fornecedor -> matches(fornecedor, normalizedContent))
                .findFirst()
                .orElse(null);
    }

    private static boolean matches(AvailableFornecedores fornecedor, String normalizedContent) {
        if (normalizedContent.contains(ConvertValues.normalizeString(fornecedor.token))) {
            return true;
        }
        if (fornecedor.equals(ATRHOL)) {
            return normalizedContent.contains(AtrholDictionary.ALIAS_FORNECEDOR)
                    || normalizedContent.contains(AtrholDictionary.FORNECEDOR);
        }
        if (fornecedor.equals(DHL)) {
            return normalizedContent.contains(DhlDictionary.ALIAS_FORNECEDOR)
                    || normalizedContent.contains(DhlDictionary.FORNECEDOR);
        }
        return false;
    }
}
