package br.com.onebyone.auto4doc.db.model;

import lombok.Builder;
import lombok.Data;

import java.io.File;
import java.nio.file.Path;

@Data
@Builder
public class ExportJobState {
    private int progress;
    private ExportJobStatus status;
    private String errorMessage;
    private Path filePath;
    private String filename;

    public static ExportJobState running(int progress) {
        return ExportJobState.builder()
                .progress(progress)
                .status(ExportJobStatus.RUNNING)
                .build();
    }

    public static ExportJobState completed(Path filePath, String filename) {
        return ExportJobState.builder()
                .progress(100)
                .status(ExportJobStatus.COMPLETED)
                .filePath(filePath)
                .filename(filename)
                .build();
    }

    public static ExportJobState failed(String errorMessage) {
        return ExportJobState.builder()
                .status(ExportJobStatus.FAILED)
                .errorMessage(errorMessage)
                .build();
    }
}
