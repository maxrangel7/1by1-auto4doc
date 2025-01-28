package br.com.onebyone.auto4doc.model;

import br.com.onebyone.auto4doc.util.SheetColumnValue;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.LinkedHashMap;
import java.util.Map;

public enum PermissaoEnum {
    ADMIN(100),
    SUPORTE(75),
    SUPERVISOR(50),
    ANALISTA(25),
    FORNECEDOR(10),
    INTEGRACAO(1);

    private final String label;
    PermissaoEnum(final int label) {
        this.label = String.valueOf(label);
    }

    @JsonValue
    @SheetColumnValue
    public String getLabel() {
        return label;
    }

    private static final Map<String, PermissaoEnum> BY_LABEL_MAP = new LinkedHashMap<>();
    static {
        for (PermissaoEnum use : PermissaoEnum.values()) {
            BY_LABEL_MAP.put(use.label, use);
        }
    }

    public static PermissaoEnum forLabel(String label) {
        return BY_LABEL_MAP.get(label);
    }
}
