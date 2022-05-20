package br.com.onebyone.auto4doc.db.repository;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public class NotaFiscalFilter {

    private String tomador;

    private String prestador;

    private Long numeroNotaInicio;

    private Long numeroNotaFim;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate dataInicio;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate dataFim;

    public String getTomador() {
        return tomador;
    }

    public void setTomador(String tomador) {
        this.tomador = tomador;
    }

    public String getPrestador() {
        return prestador;
    }

    public void setPrestador(String prestador) {
        this.prestador = prestador;
    }

    public Long getNumeroNotaInicio() {
        return numeroNotaInicio;
    }

    public void setNumeroNotaInicio(Long numeroNotaInicio) {
        this.numeroNotaInicio = numeroNotaInicio;
    }

    public Long getNumeroNotaFim() {
        return numeroNotaFim;
    }

    public void setNumeroNotaFim(Long numeroNotaFim) {
        this.numeroNotaFim = numeroNotaFim;
    }

    public LocalDate getDataInicio() {
        return dataInicio;
    }

    public void setDataInicio(LocalDate dataInicio) {
        this.dataInicio = dataInicio;
    }

    public LocalDate getDataFim() {
        return dataFim;
    }

    public void setDataFim(LocalDate dataFim) {
        this.dataFim = dataFim;
    }
}
