package br.com.onebyone.rec4doc.db.model;

import lombok.Builder;
import lombok.Getter;

@Builder
@Getter
public class ExportJobResponseDTO {
    private String jobId;
}
