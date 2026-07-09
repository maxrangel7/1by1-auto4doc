package br.com.onebyone.auto4doc.db.entity;

import br.com.onebyone.auto4doc.db.model.UploadStatus;

import javax.annotation.processing.Generated;
import javax.persistence.metamodel.SingularAttribute;
import javax.persistence.metamodel.StaticMetamodel;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Generated(value = "org.hibernate.jpamodelgen.JPAMetaModelEntityProcessor")
@StaticMetamodel(NotaCobrancaEntity.class)
public class NotaCobrancaEntity_ {
    public static volatile SingularAttribute<NotaCobrancaEntity, Long> id;
    public static volatile SingularAttribute<NotaCobrancaEntity, String> fornecedor;
    public static volatile SingularAttribute<NotaCobrancaEntity, String> estabelecimento;
    public static volatile SingularAttribute<NotaCobrancaEntity, String> numeroNota;
    public static volatile SingularAttribute<NotaCobrancaEntity, LocalDate> dataEmissao;
    public static volatile SingularAttribute<NotaCobrancaEntity, LocalDate> dataVencimento;
    public static volatile SingularAttribute<NotaCobrancaEntity, LocalDateTime> dataUpload;
    public static volatile SingularAttribute<NotaCobrancaEntity, Double> valorTotal;
    public static volatile SingularAttribute<NotaCobrancaEntity, Double> valorBruto;
    public static volatile SingularAttribute<NotaCobrancaEntity, Double> valorDesconto;
    public static volatile SingularAttribute<NotaCobrancaEntity, String> caminhoPDF;
    public static volatile SingularAttribute<NotaCobrancaEntity, UploadStatus> status;
    public static volatile SingularAttribute<NotaCobrancaEntity, MensagemEntity> mensagem;
    public static volatile SingularAttribute<NotaCobrancaEntity, UploadEntity> upload;
    public static volatile SingularAttribute<NotaCobrancaEntity, String> protocoloRecepcao;
    public static volatile SingularAttribute<NotaCobrancaEntity, String> indBaixado;
    public static volatile SingularAttribute<NotaCobrancaEntity, String> indIntegrado;
    public static volatile SingularAttribute<NotaCobrancaEntity, String> pedidoCliente;
    public static volatile SingularAttribute<NotaCobrancaEntity, LocalDate> periodoInicial;
    public static volatile SingularAttribute<NotaCobrancaEntity, LocalDate> periodoFinal;
    public static volatile SingularAttribute<NotaCobrancaEntity, String> numeroContrato;

    public static final String ID = "id";
    public static final String FORNECEDOR = "fornecedor";
    public static final String ESTABELECIMENTO = "estabelecimento";
    public static final String NUMERO_NOTA = "numeroNota";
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
    public static final String PEDIDO_CLIENTE = "pedidoCliente";
    public static final String PERIODO_INICIAL = "periodoInicial";
    public static final String PERIODO_FINAL = "periodoFinal";
    public static final String NUMERO_CONTRATO = "numeroContrato";
}

