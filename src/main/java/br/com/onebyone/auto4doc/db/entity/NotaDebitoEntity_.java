package br.com.onebyone.auto4doc.db.entity;

import br.com.onebyone.auto4doc.db.model.UploadStatus;

import javax.annotation.processing.Generated;
import javax.persistence.metamodel.SingularAttribute;
import javax.persistence.metamodel.StaticMetamodel;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Generated(value = "org.hibernate.jpamodelgen.JPAMetaModelEntityProcessor")
@StaticMetamodel(NotaDebitoEntity.class)
public class NotaDebitoEntity_ {
    public static volatile SingularAttribute<NotaDebitoEntity, Long> id;
    public static volatile SingularAttribute<NotaDebitoEntity, String> fornecedor;
    public static volatile SingularAttribute<NotaDebitoEntity, String> estabelecimento;
    public static volatile SingularAttribute<NotaDebitoEntity, String> numeroNota;
    public static volatile SingularAttribute<NotaDebitoEntity, LocalDate> dataEmissao;
    public static volatile SingularAttribute<NotaDebitoEntity, LocalDate> dataVencimento;
    public static volatile SingularAttribute<NotaDebitoEntity, LocalDateTime> dataUpload;
    public static volatile SingularAttribute<NotaDebitoEntity, Double> valorNota;
    public static volatile SingularAttribute<NotaDebitoEntity, String> indRequisitante;
    public static volatile SingularAttribute<NotaDebitoEntity, String> indAprovador;
    public static volatile SingularAttribute<NotaDebitoEntity, String> caminhoPDF;
    public static volatile SingularAttribute<NotaDebitoEntity, UploadStatus> status;
    public static volatile SingularAttribute<NotaDebitoEntity, MensagemEntity> mensagem;
    public static volatile SingularAttribute<NotaDebitoEntity, UploadEntity> upload;
    public static volatile SingularAttribute<NotaDebitoEntity, String> indBaixado;
    public static volatile SingularAttribute<NotaDebitoEntity, String> indIntegrado;
    public static volatile SingularAttribute<NotaDebitoEntity, String> protocoloRecepcao;

    public static final String ID = "id";
    public static final String FORNECEDOR = "fornecedor";
    public static final String ESTABELECIMENTO = "estabelecimento";
    public static final String NUMERO_NOTA = "numeroNota";
    public static final String DATA_EMISSAO = "dhEmissao";
    public static final String DATA_VENCIMENTO = "dataVencimento";
    public static final String DATA_UPLOAD = "dataUpload";
    public static final String VLR_NOTA = "valorND";
    public static final String IND_REQUISITANTE = "indRequisitante";
    public static final String IND_APROVADOR = "indAprovador";
    public static final String CAMINHO_PDF = "caminhoPDF";
    public static final String STATUS = "status";
    public static final String MENSAGEM = "mensagem";
    public static final String UPLOAD = "upload";
    public static final String IND_BAIXADO = "indBaixado";
    public static final String IND_INTEGRADO = "indIntegrado";
    public static final String PROTOCOLO_RECEPCAO = "protocoloRecepcao";
}

