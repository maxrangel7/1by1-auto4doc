package br.com.onebyone.auto4doc.db.repository;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class BoletoFilter {
    private Long id;
    private List<Long> ids;
    private String numeroDocumento;
    private String empresa;
    private String estabelecimento;
    private List<String> estabelecimentos;
    private String beneficiario;
    private String status;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDate dhEmiDe;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDate dhEmiAte;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDate dhVenDe;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDate dhVenAte;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime dhRecDe;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime dhRecAte;
    private String indBaixado;
    private String indIntegrado;
    private Boolean buscaExata;

    public Boolean isBuscaExata() {
        return buscaExata != null && buscaExata;
    }
}
