package br.com.onebyone.auto4doc.db.repository;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

@Data
public class NFSeFilter {
    private String empresa;
    private String tomador;
    private String prestador;
    private String numeroNotaDe;
    private String numeroNotaAte;
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate dhEmiDe;
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate dhEmiAte;
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate dhRecDe;
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate dhRecAte;
}
