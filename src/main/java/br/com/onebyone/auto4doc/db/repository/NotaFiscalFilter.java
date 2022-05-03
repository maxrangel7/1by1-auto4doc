package br.com.onebyone.auto4doc.db.repository;

import com.fasterxml.jackson.annotation.JsonProperty;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public class NotaFiscalFilter {

    //@JsonProperty("tomador")
    private String tomador;

    //@JsonProperty("prestador")
    private String prestador;

    //@JsonProperty("numeroNotaInicio")
    private Long numeroNotaInicio;

    //@JsonProperty("numeroNotaFim")
    private Long numeroNotaFim;

    //@JsonProperty("dataInicio")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate dataInicio;

    //@JsonProperty("dataFim")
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
