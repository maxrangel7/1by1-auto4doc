package br.com.onebyone.auto4doc.db.repository;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.List;

@Data
public class NFSeFilter {
    private Long id;
    private String numeroNota;
    private String empresa;
    private String estabelecimento;
    private String prestador;
    private String status;
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate dhEmiDe;
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate dhEmiAte;
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate dhRecDe;
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate dhRecAte;
    private List<Long> ids;
}
