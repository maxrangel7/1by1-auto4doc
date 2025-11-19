package br.com.onebyone.auto4doc.db.repository;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;
import java.util.List;

public class KeystoreFilter {
    private List<String> empresaId;
    private String alias;
    private String type;
    private String expired;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime validFrom;
}
