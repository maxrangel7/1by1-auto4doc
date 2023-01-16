package br.com.onebyone.auto4doc.db.model;

import br.com.onebyone.auto4doc.util.SheetColumnValue;
import com.fasterxml.jackson.annotation.JsonValue;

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
    @SheetColumnValue
    public String getLabel() {
        return label;
    }
}
