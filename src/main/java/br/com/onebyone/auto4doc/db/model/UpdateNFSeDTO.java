package br.com.onebyone.auto4doc.db.model;

import lombok.Data;

@Data
public class UpdateNFSeDTO {
    private UploadStatus status;
    private String observacao;
}
