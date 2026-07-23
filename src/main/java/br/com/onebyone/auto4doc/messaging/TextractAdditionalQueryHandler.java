package br.com.onebyone.auto4doc.messaging;

import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.service.NFSeService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import static br.com.onebyone.auto4doc.messaging.model.ConvertValues.convertValueToDouble;

@Slf4j
@Component
public class TextractAdditionalQueryHandler {
    private final NFSeService nfSeService;

    public TextractAdditionalQueryHandler(NFSeService nfSeService) {
        this.nfSeService = nfSeService;
    }

    public void handleResultQuery(String nfseId, String content) {
        try {
            NFSeEntity nfSeEntity = nfSeService.findById(Long.valueOf(nfseId));

            ObjectMapper objectMapper = new ObjectMapper();
            JsonNode jsonNode = objectMapper.readTree(content);

            if (jsonNode.has("deducao")) {
                nfSeEntity.setValorDeducao(convertValueToDouble(jsonNode.get("deducao").asText()));
            }

            if (jsonNode.has("irrf")) {
                nfSeEntity.setValorIrrf(convertValueToDouble(jsonNode.get("irrf").asText()));
            }

            if (jsonNode.has("cofins")) {
                nfSeEntity.setValorCofins(convertValueToDouble(jsonNode.get("cofins").asText()));
            }

            if (jsonNode.has("inss")) {
                nfSeEntity.setValorInss(convertValueToDouble(jsonNode.get("inss").asText()));
            }

            if (jsonNode.has("pis")) {
                nfSeEntity.setValorPis(convertValueToDouble(jsonNode.get("pis").asText()));
            }

            if (jsonNode.has("csll")) {
                nfSeEntity.setValorCsll(convertValueToDouble(jsonNode.get("csll").asText()));
            }

            if (jsonNode.has("ibs")) {
                nfSeEntity.setValorIbs(convertValueToDouble(jsonNode.get("ibs").asText()));
            }

            if (jsonNode.has("cbs")) {
                nfSeEntity.setValorCbs(convertValueToDouble(jsonNode.get("cbs").asText()));
            }

            if (jsonNode.has("pcc")) {
                nfSeEntity.setValorPcc(convertValueToDouble(jsonNode.get("pcc").asText()));
            }

            nfSeEntity.setIndBaixado("N");
            nfSeEntity.setIndIntegrado("N");

            nfSeService.saveNFSe(nfSeEntity);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }
}
