package br.com.onebyone.rec4doc.db.entity;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "nfe_tab")
public class NFeEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "id", length = 36)
    private String id;

    @Column(name = "uf") private String uf;
    @Column(name = "modelo") private String modelo;
    @Column(name = "serie") private String serie;
    @Column(name = "numero") private String numero;
    @Column(name = "dh_emissao") private LocalDateTime dhEmissao;
    @Column(name = "emitente") private String emitente;
    @Column(name = "emitente_nome") private String emitenteNome;
    @Column(name = "destinatario") private String destinatario;
    @Column(name = "vlr_total") private BigDecimal vlrTotal;
    @Column(name = "dh_recepcao") private LocalDateTime dhRecepcao;
    @Column(name = "situacao") private String situacao;
    @Column(name = "status") private String status;
    @Column(name = "manifestacao") private String manifestacao;
    @Column(name = "chave_nfe") private String chaveNfe;
    @Column(name = "caminho_xml") private String caminhoXml;
    @Column(name = "caminho_pdf") private String caminhoPdf;
    @Column(name = "protocolo_autorizacao_numero") private String protocoloAutorizacaoNumero;
    @Column(name = "protocolo_autorizacao_dh_recbto") private LocalDateTime protocoloAutorizacaoDhRecbto;
    @Column(name = "indicador_integrado") private String indicadorIntegrado;
    @Column(name = "observacao") private String observacao;
    @Column(name = "nsu") private String nsu;
}
