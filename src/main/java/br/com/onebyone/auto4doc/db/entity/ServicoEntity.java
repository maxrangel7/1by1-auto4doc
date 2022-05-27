package br.com.onebyone.auto4doc.db.entity;

import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;

@Data
@Entity
@Table(name = "servicos")
public class ServicoEntity {
    @Id
    @Column(name = "codigo_servico")
    private String codigoServico;

    @Column(name = "descricao")
    private String descricao;
}
