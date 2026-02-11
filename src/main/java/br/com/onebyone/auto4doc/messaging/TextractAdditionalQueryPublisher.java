package br.com.onebyone.auto4doc.messaging;

import br.com.onebyone.auto4doc.config.AwsS3Config;
import io.awspring.cloud.messaging.core.QueueMessagingTemplate;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
public class TextractAdditionalQueryPublisher {
    private final QueueMessagingTemplate queueMessagingTemplate;
    private final AwsS3Config awsS3Config;

    @Setter
    @Value("${auto4doc.queue.consulta.entrada}")
    private String filaConsultaIn;

    public TextractAdditionalQueryPublisher(QueueMessagingTemplate queueMessagingTemplate, AwsS3Config awsS3Config) {
        this.queueMessagingTemplate = queueMessagingTemplate;
        this.awsS3Config = awsS3Config;
    }

    public void publish(String messageBody, Map<String, Object> messageHeaders) {
        messageHeaders.put("bucket", awsS3Config.getBaseBucketName());

        log.info(
                "Sending message to {} with headers={} and body = {}.",
                filaConsultaIn,
                messageHeaders,
                messageBody);
        this.queueMessagingTemplate.convertAndSend(this.filaConsultaIn, messageBody, messageHeaders);
    }
}
