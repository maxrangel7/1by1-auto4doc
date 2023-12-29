package br.com.onebyone.auto4doc.db.entity;

import br.com.onebyone.auto4doc.db.model.UploadStatus;
import br.com.onebyone.auto4doc.util.SheetColumnName;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Type;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import org.springframework.format.annotation.DateTimeFormat;

import javax.persistence.*;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

@Getter
@Setter
@ToString
@EntityListeners(AuditingEntityListener.class)
@Entity
@Table(name = "upload_tab")
public class UploadEntity implements Serializable {
    private static final long serialVersionUID = 2405172041950251807L;
    @Id
    @Type(type = "uuid-char")
    private UUID id = UUID.randomUUID();

    @Column(name = "nome_arquivo")
    private String nomeArquivo;

    @Column(name = "data_envio")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDateTime dataEnvio;

    @Column(name = "situacao")
    @Enumerated(EnumType.STRING)
    private UploadStatus situacao;

    @Column(name = "razao_social")
    private String razaoSocial;

    @OneToOne
    @JoinColumn(name = "cnpj_prestador", referencedColumnName = "cpf_cnpj")
    private PrestadorEntity prestador;

    @OneToOne
    @JoinColumn(name = "cnpj_tomador", referencedColumnName = "cpf_cnpj")
    private EstabelecimentoEntity tomador;

    @Column(name = "numero_nota")
    private String numeroNota;

    @Column(name = "serie_nota")
    private String serieNota;

    @Column(name = "data_emissao")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDateTime dataEmissao;

    @Column(name = "observacao")
    private String observacao;

    @OneToOne
    @JoinColumn(name = "msg_cod", referencedColumnName = "codigo")
    private MensagemEntity mensagem;

    @Column(name = "protocolo")
    private String protocolo;

    @OneToOne
    @JoinColumn(name = "usuario_id", referencedColumnName = "id")
    private UsuarioEntity usuario;

    @Column(name = "dh_previsao_pagamento")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    @SheetColumnName(name = "Data Previsão de Pagamento", datePattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime dhPrevisaoPagamento;

    @Column(name = "ordem_servico")
    @SheetColumnName(name = "Ordem servico")
    private String ordemServico;

    @Column(name = "editable")
    private boolean editable;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UploadEntity that = (UploadEntity) o;
        return editable == that.editable && Objects.equals(id, that.id) && Objects.equals(nomeArquivo, that.nomeArquivo) && Objects.equals(dataEnvio, that.dataEnvio) && situacao == that.situacao && Objects.equals(razaoSocial, that.razaoSocial) && Objects.equals(prestador, that.prestador) && Objects.equals(tomador, that.tomador) && Objects.equals(numeroNota, that.numeroNota) && Objects.equals(serieNota, that.serieNota) && Objects.equals(dataEmissao, that.dataEmissao) && Objects.equals(observacao, that.observacao) && Objects.equals(mensagem, that.mensagem) && Objects.equals(protocolo, that.protocolo) && Objects.equals(usuario, that.usuario) && Objects.equals(dhPrevisaoPagamento, that.dhPrevisaoPagamento) && Objects.equals(ordemServico, that.ordemServico);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, nomeArquivo, dataEnvio, situacao, razaoSocial, prestador, tomador, numeroNota, serieNota, dataEmissao, observacao, mensagem, protocolo, usuario, dhPrevisaoPagamento, ordemServico, editable);
    }
}