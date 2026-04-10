package br.com.onebyone.auto4doc.db.entity;

import br.com.onebyone.auto4doc.db.model.UploadStatus;
import br.com.onebyone.auto4doc.model.transformation.SourceModel;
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
public class UploadEntity implements Serializable, SourceModel {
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
    @JoinColumn(name = "cnpj_beneficiario", referencedColumnName = "cpf_cnpj")
    private BeneficiarioEntity beneficiario;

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
    private LocalDateTime dhPrevisaoPagamento;

    @Column(name = "ordem_servico")
    private String ordemServico;

    @Column(name = "ordem_servico_linha")
    private String ordemServicoLinha;

    @Column(name = "editable")
    private boolean editable;

    @Column(name = "ind_editar", insertable = false)
    private String indEditar;

    @Column(name = "ind_excluir", insertable = false)
    private String indExcluir;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UploadEntity upload = (UploadEntity) o;
        return editable == upload.editable && Objects.equals(id, upload.id) && Objects.equals(nomeArquivo, upload.nomeArquivo) && Objects.equals(dataEnvio, upload.dataEnvio) && situacao == upload.situacao && Objects.equals(razaoSocial, upload.razaoSocial) && Objects.equals(prestador, upload.prestador) && Objects.equals(beneficiario, upload.beneficiario) && Objects.equals(tomador, upload.tomador) && Objects.equals(numeroNota, upload.numeroNota) && Objects.equals(serieNota, upload.serieNota) && Objects.equals(dataEmissao, upload.dataEmissao) && Objects.equals(observacao, upload.observacao) && Objects.equals(mensagem, upload.mensagem) && Objects.equals(protocolo, upload.protocolo) && Objects.equals(usuario, upload.usuario) && Objects.equals(dhPrevisaoPagamento, upload.dhPrevisaoPagamento) && Objects.equals(ordemServico, upload.ordemServico) && Objects.equals(ordemServicoLinha, upload.ordemServicoLinha) && Objects.equals(indEditar, upload.indEditar) && Objects.equals(indExcluir, upload.indExcluir);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, nomeArquivo, dataEnvio, situacao, razaoSocial, prestador, beneficiario, tomador, numeroNota, serieNota, dataEmissao, observacao, mensagem, protocolo, usuario, dhPrevisaoPagamento, ordemServico, ordemServicoLinha, editable, indEditar, indExcluir);
    }
}