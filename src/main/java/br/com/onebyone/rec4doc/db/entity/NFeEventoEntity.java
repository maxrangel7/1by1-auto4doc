package br.com.onebyone.rec4doc.db.entity;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;
import java.io.Serializable;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "nfe_evento_tab")
public class NFeEventoEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "id", length = 36)
    private String id;

    @Column(name = "chave_nfe") private String chaveNfe;
    @Column(name = "tipo_evento") private String tipoEvento;
    @Column(name = "descricao_evento") private String descricaoEvento;
    @Column(name = "protocolo") private String protocolo;
    @Column(name = "dh_evento") private LocalDateTime dhEvento;
    @Column(name = "nsu") private String nsu;
}
