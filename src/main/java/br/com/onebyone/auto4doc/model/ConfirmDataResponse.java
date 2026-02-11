package br.com.onebyone.auto4doc.model;

import lombok.Data;

@Data
public class ConfirmDataResponse {
    private String errorMessage;
    private boolean success;
    private String debugMessage;
}
