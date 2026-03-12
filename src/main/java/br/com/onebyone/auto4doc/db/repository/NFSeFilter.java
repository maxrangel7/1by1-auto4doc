package br.com.onebyone.auto4doc.db.repository;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class NFSeFilter {
    private Long id;
    private List<Long> ids;
    private String numeroNota;
    private String empresa;
    private String estabelecimento;
    private List<String> estabelecimentos;
    private String prestador;
    private String status;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime dhEmiDe;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime dhEmiAte;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime dhRecDe;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime dhRecAte;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime dhUltimaAlteracaoPrestador;
    private String indBaixado;
    private String indIntegrado;
    private String cancelada;
    private String indPossuiCce;
    private Boolean buscaExata;

    public Boolean isBuscaExata() {
        return buscaExata != null && buscaExata;
    }
}
