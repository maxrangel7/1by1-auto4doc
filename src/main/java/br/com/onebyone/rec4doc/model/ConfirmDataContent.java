package br.com.onebyone.rec4doc.model;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ConfirmDataContent implements ApiModel{
    private long downloadedInvoiceId;
}
