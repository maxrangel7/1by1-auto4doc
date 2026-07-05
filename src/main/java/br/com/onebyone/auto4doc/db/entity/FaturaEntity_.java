package br.com.onebyone.auto4doc.db.entity;

import br.com.onebyone.auto4doc.db.model.UploadStatus;

import javax.annotation.processing.Generated;
import javax.persistence.metamodel.SingularAttribute;
import javax.persistence.metamodel.StaticMetamodel;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Generated(value = "org.hibernate.jpamodelgen.JPAMetaModelEntityProcessor")
@StaticMetamodel(FaturaEntity.class)
public class FaturaEntity_ {
    public static volatile SingularAttribute<FaturaEntity, Long> id;
    public static volatile SingularAttribute<FaturaEntity, String> fornecedor;
    public static volatile SingularAttribute<FaturaEntity, String> estabelecimento;
    public static volatile SingularAttribute<FaturaEntity, String> numeroFatura;
    public static volatile SingularAttribute<FaturaEntity, LocalDate> dataEmissao;
    public static volatile SingularAttribute<FaturaEntity, LocalDate> dataVencimento;
    public static volatile SingularAttribute<FaturaEntity, LocalDateTime> dataUpload;
    public static volatile SingularAttribute<FaturaEntity, Double> valorTotal;
    public static volatile SingularAttribute<FaturaEntity, Double> valorBruto;
    public static volatile SingularAttribute<FaturaEntity, Double> valorDesconto;
    public static volatile SingularAttribute<FaturaEntity, String> caminhoPDF;
    public static volatile SingularAttribute<FaturaEntity, UploadStatus> status;
    public static volatile SingularAttribute<FaturaEntity, MensagemEntity> mensagem;
    public static volatile SingularAttribute<FaturaEntity, UploadEntity> upload;
    public static volatile SingularAttribute<FaturaEntity, String> indBaixado;
    public static volatile SingularAttribute<FaturaEntity, String> indIntegrado;
    public static volatile SingularAttribute<FaturaEntity, String> protocoloRecepcao;

    public static final String ID = "id";
    public static final String FORNECEDOR = "fornecedor";
    public static final String ESTABELECIMENTO = "estabelecimento";
    public static final String NUMERO_FATURA = "numeroFatura";
    public static final String DATA_EMISSAO = "dataEmissao";
    public static final String DATA_VENCIMENTO = "dataVencimento";
    public static final String DATA_UPLOAD = "dataUpload";
    public static final String VLR_TOTAL = "valorTotal";
    public static final String VLR_BRUTO = "valorBruto";
    public static final String VLR_DESCONTO = "valorDesconto";
    public static final String CAMINHO_PDF = "caminhoPDF";
    public static final String STATUS = "status";
    public static final String MENSAGEM = "mensagem";
    public static final String UPLOAD = "upload";
    public static final String IND_BAIXADO = "indBaixado";
    public static final String IND_INTEGRADO = "indIntegrado";
    public static final String PROTOCOLO_RECEPCAO = "protocoloRecepcao";
}

