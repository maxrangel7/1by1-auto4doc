package br.com.onebyone.auto4doc.db.model;

import br.com.onebyone.auto4doc.util.SheetColumnValue;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.LinkedHashMap;
import java.util.Map;

public enum UploadStatus {
    PROCESSING("Em processamento"),
    RECEIVED("Recepcionado"),
    RECEIVED_ADN("Recepcionado ADN"),
    ACCEPTED("Aceito"),
    REJECTED("Rejeitado"),
    WAITING("Em espera");

    private final String label;
    UploadStatus(final String label) {
        this.label = label;
    }

    @JsonValue
    @SheetColumnValue
    public String getLabel() {
        return label;
    }

    private static final Map<String, UploadStatus> BY_LABEL_MAP = new LinkedHashMap<>();
    static {
        for (UploadStatus use : UploadStatus.values()) {
            BY_LABEL_MAP.put(use.label, use);
        }
    }

    public static UploadStatus forLabel(String label) {
        return BY_LABEL_MAP.get(label);
    }
}
