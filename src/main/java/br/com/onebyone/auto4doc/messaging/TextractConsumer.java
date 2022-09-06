package br.com.onebyone.auto4doc.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import io.awspring.cloud.messaging.listener.SqsMessageDeletionPolicy;
import io.awspring.cloud.messaging.listener.annotation.SqsListener;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.text.ParseException;

@Slf4j
@Component
public class TextractConsumer {

    private final TextractHandler textractHandler;

    public TextractConsumer(TextractHandler textractHandler) {
        this.textractHandler = textractHandler;
    }

    @SqsListener(value = "${auto4doc.queue.entrada}", deletionPolicy = SqsMessageDeletionPolicy.ON_SUCCESS)
    public void createNFSeFromSQS(@Payload JsonNode json, @Header(name = "processId") String processId) throws ParseException {
        log.info("Nota fiscal processada recebida da fila");
        if (json.size() == 0) {
            return;
        }
        String content = json.get("content").asText();
        textractHandler.handle(processId, content);
    }
}
