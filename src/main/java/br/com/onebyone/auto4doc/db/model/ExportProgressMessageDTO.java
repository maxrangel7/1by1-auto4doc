package br.com.onebyone.auto4doc.db.model;

import lombok.Builder;

@Builder
public record ExportProgressMessageDTO(int progress, String status, String errorMessage) {
}
