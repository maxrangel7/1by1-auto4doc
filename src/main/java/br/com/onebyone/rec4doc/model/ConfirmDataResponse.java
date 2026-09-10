package br.com.onebyone.rec4doc.model;

import lombok.Data;

@Data
public class ConfirmDataResponse {
    private String errorMessage;
    private boolean success;
    private String debugMessage;
}
