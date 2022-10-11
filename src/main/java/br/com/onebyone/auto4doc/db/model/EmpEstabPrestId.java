package br.com.onebyone.auto4doc.db.model;

import javax.persistence.Column;
import javax.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class EmpEstabPrestId implements Serializable {
    @Column(name = "emp_id")
    Integer empId;
    @Column(name = "estab_id")
    Integer estabId;
    @Column(name = "prest_id")
    Integer prestId;

    public EmpEstabPrestId() {
    }

    public EmpEstabPrestId(Integer empId, Integer estabId, Integer prestId) {
        this.empId = empId;
        this.estabId = estabId;
        this.prestId = prestId;
    }

    public Integer getEmpId() {
        return empId;
    }

    public void setEmpId(Integer empId) {
        this.empId = empId;
    }

    public Integer getEstabId() {
        return estabId;
    }

    public void setEstabId(Integer estabId) {
        this.estabId = estabId;
    }

    public Integer getPrestId() {
        return prestId;
    }

    public void setPrestId(Integer prestId) {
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
