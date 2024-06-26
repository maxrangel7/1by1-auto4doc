package br.com.onebyone.auto4doc.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import io.awspring.cloud.messaging.listener.SqsMessageDeletionPolicy;
import io.awspring.cloud.messaging.listener.annotation.SqsListener;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class TextractAdditionalQueryConsumer {
    private final TextractHandler textractHandler;

    public TextractAdditionalQueryConsumer(TextractHandler textractHandler) {
        this.textractHandler = textractHandler;
    }

    @SqsListener(value = "${auto4doc.queue.consulta.saida}", deletionPolicy = SqsMessageDeletionPolicy.ON_SUCCESS)
    public void updateNFSeFromSQS(@Payload JsonNode json, @Header(name = "processId") String processId) {
        log.info("Resultado da consulta - processo {}", processId);
        if (!json.isEmpty()) {
            textractHandler.handleResultQuery(processId, json.get("content").asText());
        }
    }
}
