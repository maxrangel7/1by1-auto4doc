package br.com.onebyone.auto4doc.messaging;

import io.awspring.cloud.messaging.core.QueueMessagingTemplate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
public class TextractAdditionalQueryPublisher {
    private final QueueMessagingTemplate queueMessagingTemplate;

    @Value("${auto4doc.queue.consulta.entrada}")
    private String filaConsultaIn;

    public TextractAdditionalQueryPublisher(QueueMessagingTemplate queueMessagingTemplate) {
        this.queueMessagingTemplate = queueMessagingTemplate;
    }

    public void setFilaConsultaIn(String filaConsultaIn) {
        this.filaConsultaIn = filaConsultaIn;
    }

    public void publish(String messageBody, Map<String, Object> messageHeaders) {
        log.info(
                "Sending message to {} with headers={} and body = {}.",
                filaConsultaIn,
                messageHeaders,
                messageBody);
        this.queueMessagingTemplate.convertAndSend(this.filaConsultaIn, messageBody, messageHeaders);
    }
}
