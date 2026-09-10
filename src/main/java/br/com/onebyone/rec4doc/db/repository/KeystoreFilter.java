package br.com.onebyone.rec4doc.db.repository;

import lombok.Data;

@Data
public class KeystoreFilter {
    private String empresaId;
    private String alias;
    private String expired;
}
