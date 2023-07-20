package br.com.onebyone.auto4doc.model;

import br.com.onebyone.auto4doc.model.transformation.MessageFormatResponse;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonRootName;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;
import lombok.*;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

@Slf4j
@Getter
@Setter
@ToString
@Builder
@JacksonXmlRootElement(localName = "nfses")
public class NFSeDTOList implements MessageFormatResponse {
    @JacksonXmlElementWrapper(useWrapping = false)
    @JacksonXmlProperty(localName = "nfse")
    @JsonProperty("nfses")
    List<NFSeDTO> dtoList;

    /**
     * Uses Jackson to convert this instance in a JSON string
     *
     * @return JSON string representing this instance
     */
    @SneakyThrows
    public String asJsonString() {
        ObjectMapper objectMapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
        try {
            return objectMapper.writeValueAsString(this);
        } catch (JsonProcessingException e) {
            log.error(
                    "Error converting NFSeDTO to JSON string, method will return empty string. Object Details = {}",
                    this,
                    e);
            return "";
        }
    }

    /**
     * Uses Jackson to convert this instance in XML string
     *
     * @return XML string representing this instance
     */
    @SneakyThrows
    public String asXmlString() {
        ObjectMapper objectMapper = new XmlMapper();
        objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
        try {
            return objectMapper.writeValueAsString(this);
        } catch (JsonProcessingException e) {
            log.error(
                    "Error converting NFSeDTO to XML string, method will return empty string. Object Details = {}",
                    this,
                    e);
            return "";
        }
    }
}
