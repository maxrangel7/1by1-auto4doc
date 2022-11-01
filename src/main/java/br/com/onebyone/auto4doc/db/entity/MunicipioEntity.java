package br.com.onebyone.auto4doc.db.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;

@Data
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "municipio_tab")
public class MunicipioEntity {

    @Id
    @Column(name = "codigo")
    private String codigo;

    @Column(name = "nome")
    private String nome;
}
