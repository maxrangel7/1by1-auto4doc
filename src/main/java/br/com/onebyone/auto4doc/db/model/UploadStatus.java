package br.com.onebyone.auto4doc.db.model;

import com.fasterxml.jackson.annotation.JsonValue;

import java.util.LinkedHashMap;
import java.util.Map;

public enum UploadStatus {
    PROCESSING("Em processamento"),
    RECEIVED("Recepcionado"),
    ACCEPTED("Aceito"),
    REJECTED("Rejeitado"),
    WAITING("Em espera");

    private final String label;
    UploadStatus(final String label) {
        this.label = label;
    }

    @JsonValue
    public String getLabel() {
        return label;
    }

}
