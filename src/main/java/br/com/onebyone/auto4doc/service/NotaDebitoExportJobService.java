package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.NotaDebitoEntity;
import br.com.onebyone.auto4doc.db.model.ExportJobStatus;
import br.com.onebyone.auto4doc.db.model.ExportJobState;
import br.com.onebyone.auto4doc.db.model.ExportProgressMessageDTO;
import br.com.onebyone.auto4doc.db.repository.NotaDebitoFilter;
import br.com.onebyone.auto4doc.model.NotaDebitoFlatDTO;
import br.com.onebyone.auto4doc.model.transformation.NotaDebitoEntityToNotaDebitoFlatDTO;
import br.com.onebyone.auto4doc.util.ExcelFileCreator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.IntConsumer;

@Slf4j
@Service
public class NotaDebitoExportJobService {

    private static final String EXPORT_TOPIC_PREFIX = "/topic/export/";
    private static final int REMOVE_AFTER_FAILED_SECONDS = 15;

    private static final ScheduledExecutorService removeDelayExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r);
        t.setDaemon(true);
        return t;
    });

    private final NotaDebitoService notaDebitoService;
    private final ExportProgressStore exportProgressStore;
    private final SimpMessagingTemplate messagingTemplate;
    private final ExcelFileCreator excelFileCreator;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyyMMddHHmmss");

    public NotaDebitoExportJobService(NotaDebitoService notaDebitoService,
                                 ExportProgressStore exportProgressStore,
                                 SimpMessagingTemplate messagingTemplate,
                                 ExcelFileCreator excelFileCreator) {
        this.notaDebitoService = notaDebitoService;
        this.exportProgressStore = exportProgressStore;
        this.messagingTemplate = messagingTemplate;
        this.excelFileCreator = excelFileCreator;
    }

    @Async("exportTaskExecutor")
    public void runExport(String jobId, NotaDebitoFilter notaDebitoFilter) {
        log.info("[Export] jobId={} iniciando exportação", jobId);
        try {
            List<NotaDebitoEntity> notaDebitoEntityList = notaDebitoService.search(notaDebitoFilter);

            log.info("[Export] jobId={} total de registros para exportar: {}", jobId, notaDebitoEntityList.size());
            if (notaDebitoEntityList.isEmpty()) {
                log.warn("[Export] jobId={} nenhum registro encontrado", jobId);
                sendProgress(jobId, ExportProgressMessageDTO.builder()
                        .progress(0)
                        .status(ExportJobStatus.FAILED.name())
                        .errorMessage("Nenhum registro encontrado para exportar.")
                        .build());
                exportProgressStore.put(jobId, ExportJobState.failed("Nenhum registro encontrado para exportar."));
                scheduleRemoveAfterFailed(jobId);
                return;
            }

            List<NotaDebitoFlatDTO> notaDebitoFlatDTOS = new ArrayList<>();
            for (NotaDebitoEntity notaDebito : notaDebitoEntityList) {
                notaDebitoFlatDTOS.add(new NotaDebitoEntityToNotaDebitoFlatDTO().transform(notaDebito));
            }

            String filename = String.format("notaDebito_%s.xlsx", dateFormat.format(new Date()));
            Path tempDir = Files.createTempDirectory("auto4doc_export_");
            File outputFile = new File(tempDir.toFile(), filename);

            IntConsumer progressConsumer = percent -> {
                if (percent % 25 == 0 || percent == 99) {
                    log.info("[Export] jobId={} progresso: {}%", jobId, percent);
                }
                exportProgressStore.updateProgress(jobId, percent);
                sendProgress(jobId, ExportProgressMessageDTO.builder()
                        .progress(percent)
                        .status(ExportJobStatus.RUNNING.name())
                        .build());
            };

            log.info("[Export] jobId={} gerando planilha ({} linhas)...", jobId, notaDebitoFlatDTOS.size());
            File file = excelFileCreator.createLargeFile(notaDebitoFlatDTOS, outputFile.getAbsolutePath(), progressConsumer);

            Path filePath = file.toPath();
            log.info("[Export] jobId={} planilha gerada com sucesso, enviando 100%", jobId);
            exportProgressStore.put(jobId, ExportJobState.completed(filePath, file.getName()));
            sendProgress(jobId, ExportProgressMessageDTO.builder()
                    .progress(100)
                    .status(ExportJobStatus.COMPLETED.name())
                    .build());
        } catch (Exception e) {
            log.error("[Export] jobId={} falha na exportação: {}", jobId, e.getMessage(), e);
            sendProgress(jobId, ExportProgressMessageDTO.builder()
                    .progress(0)
                    .status(ExportJobStatus.FAILED.name())
                    .errorMessage(e.getMessage() != null ? e.getMessage() : "Erro ao gerar planilha.")
                    .build());
            exportProgressStore.put(jobId, ExportJobState.failed(e.getMessage()));
            scheduleRemoveAfterFailed(jobId);
        }
    }

    private void scheduleRemoveAfterFailed(String jobId) {
        removeDelayExecutor.schedule(() -> {
            try {
                exportProgressStore.remove(jobId);
                log.debug("[Export] jobId={} removido do store após delay", jobId);
            } catch (Exception ex) {
                log.warn("[Export] jobId={} erro ao remover do store: {}", jobId, ex.getMessage());
            }
        }, REMOVE_AFTER_FAILED_SECONDS, TimeUnit.SECONDS);
    }

    private void sendProgress(String jobId, ExportProgressMessageDTO message) {
        try {
            String destination = EXPORT_TOPIC_PREFIX + jobId;
            messagingTemplate.convertAndSend(destination, message);
            log.debug("[Export] jobId={} enviado via WS para {}: progress={} status={}", jobId, destination, message.getProgress(), message.getStatus());
        } catch (Exception e) {
            log.warn("[Export] jobId={} falha ao enviar progresso via WS: {}", jobId, e.getMessage());
        }
    }
}
