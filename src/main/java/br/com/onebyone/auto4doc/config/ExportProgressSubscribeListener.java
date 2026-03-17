package br.com.onebyone.auto4doc.config;

import br.com.onebyone.auto4doc.db.model.ExportJobStatus;
import br.com.onebyone.auto4doc.db.model.ExportProgressMessageDTO;
import br.com.onebyone.auto4doc.service.ExportProgressStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionSubscribeEvent;

/**
 * Quando um cliente se inscreve em /topic/export/{jobId}, envia imediatamente o estado atual
 * do job (progresso, status). Assim quem conectou "tarde" não perde os eventos já enviados.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExportProgressSubscribeListener {

    private static final String EXPORT_TOPIC_PREFIX = "/topic/export/";

    private final ExportProgressStore exportProgressStore;
    private final SimpMessagingTemplate messagingTemplate;

    @EventListener
    public void onSubscribe(SessionSubscribeEvent event) {
        String destination = SimpMessageHeaderAccessor.wrap(event.getMessage()).getDestination();
        if (destination == null || !destination.startsWith(EXPORT_TOPIC_PREFIX)) {
            return;
        }
        String jobId = destination.substring(EXPORT_TOPIC_PREFIX.length());
        exportProgressStore.get(jobId).ifPresent(state -> {
            ExportProgressMessageDTO dto = ExportProgressMessageDTO.builder()
                    .progress(state.getProgress())
                    .status(state.getStatus() != null ? state.getStatus().name() : null)
                    .errorMessage(state.getErrorMessage())
                    .build();
            try {
                messagingTemplate.convertAndSend(destination, dto);
                log.debug("[Export] jobId={} estado atual enviado ao inscrever: progress={} status={}", jobId, dto.getProgress(), dto.getStatus());
            } catch (Exception e) {
                log.warn("[Export] jobId={} falha ao enviar estado ao inscrever: {}", jobId, e.getMessage());
            }
        });
    }
}
