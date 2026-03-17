package br.com.onebyone.auto4doc.db.model;

import lombok.Builder;
import lombok.Getter;

@Builder
@Getter
public class ExportProgressMessageDTO {
    private int progress;
    private String status;
    private String errorMessage;
}
