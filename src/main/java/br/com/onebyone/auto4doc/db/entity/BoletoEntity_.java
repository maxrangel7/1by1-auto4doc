package br.com.onebyone.auto4doc.db.entity;

import br.com.onebyone.auto4doc.db.model.UploadStatus;

import javax.annotation.processing.Generated;
import javax.persistence.metamodel.SingularAttribute;
import javax.persistence.metamodel.StaticMetamodel;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Generated(value = "org.hibernate.jpamodelgen.JPAMetaModelEntityProcessor")
@StaticMetamodel(BoletoEntity.class)
public class BoletoEntity_ {
    public static volatile SingularAttribute<BoletoEntity, Long> id;
    public static volatile SingularAttribute<BoletoEntity, String> beneficiario;
    public static volatile SingularAttribute<BoletoEntity, String> pagador;
    public static volatile SingularAttribute<BoletoEntity, String> numeroBoleto;
    public static volatile SingularAttribute<BoletoEntity, String> especieDocumento;
    public static volatile SingularAttribute<BoletoEntity, String> especieMoeda;
    public static volatile SingularAttribute<BoletoEntity, LocalDate> dataDocumento;
    public static volatile SingularAttribute<BoletoEntity, LocalDate> dataVencimento;
    public static volatile SingularAttribute<BoletoEntity, Double> valorDeducao;
    public static volatile SingularAttribute<BoletoEntity, Double> valorDocumento;
    public static volatile SingularAttribute<BoletoEntity, Double> valorCobrado;
    public static volatile SingularAttribute<BoletoEntity, Double> valorDesconto;
    public static volatile SingularAttribute<BoletoEntity, Double> valorMulta;
    public static volatile SingularAttribute<BoletoEntity, Double> valorAcrescimo;
    public static volatile SingularAttribute<BoletoEntity, String> codigoBarras;
    public static volatile SingularAttribute<BoletoEntity, String> aceite;
    public static volatile SingularAttribute<BoletoEntity, String> caminhoPDF;
    public static volatile SingularAttribute<BoletoEntity, UploadStatus> status;
    public static volatile SingularAttribute<BoletoEntity, MensagemEntity> mensagem;
    public static volatile SingularAttribute<BoletoEntity, UploadEntity> upload;
    public static volatile SingularAttribute<BoletoEntity, String> carteira;

    public static final String ID = "id";
    public static final String BENEFICIARIO = "beneficiario";
    public static final String PAGADOR = "pagador";
    public static final String NUMERO_BOLETO = "numeroBoleto";
    public static final String ESPECIE_DOCUMENTO = "especieDocumento";
    public static final String ESPECIE_MOEDA = "especieMoeda";
    public static final String DATA_DOCUMENTO = "dataDocumento";
    public static final String DATA_VENCIMENTO = "dataVencimento";
    public static final String VLR_DOCUMENTO = "valorDocumento";
    public static final String VLR_COBRADO = "valorCobrado";
    public static final String VLR_DESCONTO = "valorDesconto";
    public static final String VLR_DEDUCAO = "valorDeducao";
    public static final String VLR_MULTA = "valorMulta";
    public static final String VLR_ACRESCIMO = "valorAcrescimo";
    public static final String CODIGO_BARRAS = "codigoBarras";
    public static final String ACEITE = "aceite";
    public static final String CARTEIRA = "carteira";
    public static final String CAMINHO_PDF = "caminhoPDF";
    public static final String STATUS = "status";
    public static final String MENSAGEM = "mensagem";
    public static final String UPLOAD = "upload";
}

