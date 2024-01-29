package br.com.onebyone.auto4doc.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class ConfirmDataRequest implements ApiModel{
    @JsonProperty("invoices")
    private List<ConfirmDataContent> confirmDataContent;
}
