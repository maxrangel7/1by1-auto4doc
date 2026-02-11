package br.com.onebyone.auto4doc.db.model;

import javax.persistence.Column;
import javax.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class EmpEstabPrestId implements Serializable {
    @Column(name = "emp_id")
    String empId;
    @Column(name = "estab_id")
    String estabId;
    @Column(name = "prest_id")
    String prestId;

    public EmpEstabPrestId() {
    }

    public EmpEstabPrestId(String empId, String estabId, String prestId) {
        this.empId = empId;
        this.estabId = estabId;
        this.prestId = prestId;
    }

    public String getEmpId() {
        return empId;
    }

    public void setEmpId(String empId) {
        this.empId = empId;
    }

    public String getEstabId() {
        return estabId;
    }

    public void setEstabId(String estabId) {
        this.estabId = estabId;
    }

    public String getPrestId() {
        return prestId;
    }

    public void setPrestId(String prestId) {
        this.prestId = prestId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        EmpEstabPrestId that = (EmpEstabPrestId) o;
        return Objects.equals(empId, that.empId) && Objects.equals(estabId, that.estabId) && Objects.equals(prestId, that.prestId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(empId, estabId, prestId);
    }
}
