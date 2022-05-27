package br.com.onebyone.auto4doc.db.entity;

import lombok.Data;

import javax.persistence.Embeddable;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import java.io.Serializable;

@Data
@Embeddable
public class EmpresaPrestadorId implements Serializable {
    @ManyToOne
    @JoinColumn(name = "cnpjcpf_emp", referencedColumnName="cnpjcpf_emp")
    private EmpresaEntity empresa;

    @ManyToOne
    @JoinColumn(name = "cnpjcpf_pres", referencedColumnName="cnpjcpf_prest")
    private PrestadorEntity prestador;
}
