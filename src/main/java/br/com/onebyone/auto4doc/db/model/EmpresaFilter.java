package br.com.onebyone.auto4doc.db.model;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

@Data
public class EmpresaFilter {
    private String empresa;
    private String estabelecimento;
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate periodoRecDe;
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate periodoRecAte;
}
