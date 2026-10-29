package br.com.onebyone.rec4doc.db.repository;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class NFeFilter {
    private String id;
    private List<String> ids;
    private String numero;
    private String chave;
    private String emitente;
    private String destinatario;
    private List<String> estabelecimentos; // CNPJs destinatários que o usuário pode ver
    private String status;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime dhEmiDe;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime dhEmiAte;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime dhRecDe;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime dhRecAte;
}
