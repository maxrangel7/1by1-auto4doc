package br.com.onebyone.auto4doc.db.model;

import java.io.Serializable;
import java.util.Objects;

public class MunicipioServicoId implements Serializable {
    private String municipioCodigo;
    private String servicoCodigo;

    public MunicipioServicoId() {
    }

    public MunicipioServicoId(String municipioCodigo, String servicoCodigo) {
        this.municipioCodigo = municipioCodigo;
        this.servicoCodigo = servicoCodigo;
    }

    public String getMunicipioCodigo() {
        return municipioCodigo;
    }

    public void setMunicipioCodigo(String municipioCodigo) {
        this.municipioCodigo = municipioCodigo;
    }

    public String getServicoCodigo() {
        return servicoCodigo;
    }

    public void setServicoCodigo(String servicoCodigo) {
        this.servicoCodigo = servicoCodigo;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MunicipioServicoId that = (MunicipioServicoId) o;
        return Objects.equals(municipioCodigo, that.municipioCodigo) && Objects.equals(servicoCodigo, that.servicoCodigo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(municipioCodigo, servicoCodigo);
    }
}
