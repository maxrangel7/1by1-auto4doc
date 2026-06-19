package br.com.onebyone.auto4doc.db.entity;

import br.com.onebyone.auto4doc.db.model.UploadStatus;

import javax.annotation.processing.Generated;
import javax.persistence.metamodel.SingularAttribute;
import javax.persistence.metamodel.StaticMetamodel;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Generated(value = "org.hibernate.jpamodelgen.JPAMetaModelEntityProcessor")
@StaticMetamodel(GuiasEntity.class)
public class GuiasEntity_ {
    public static volatile SingularAttribute<GuiasEntity, Long> id;
    public static volatile SingularAttribute<GuiasEntity, String> arrecadador;
    public static volatile SingularAttribute<GuiasEntity, String> estabelecimento;
    public static volatile SingularAttribute<GuiasEntity, String> numeroGuia;
    public static volatile SingularAttribute<GuiasEntity, String> cadastro;
    public static volatile SingularAttribute<GuiasEntity, LocalDate> dataDocumento;
    public static volatile SingularAttribute<GuiasEntity, LocalDate> dataVencimento;
    public static volatile SingularAttribute<GuiasEntity, LocalDateTime> dataUpload;
    public static volatile SingularAttribute<GuiasEntity, String> impostoInfo;
    public static volatile SingularAttribute<GuiasEntity, Double> valorReceita;
    public static volatile SingularAttribute<GuiasEntity, Double> valorDocumento;
    public static volatile SingularAttribute<GuiasEntity, Double> valorJuros;
    public static volatile SingularAttribute<GuiasEntity, Double> valorMulta;
    public static volatile SingularAttribute<GuiasEntity, Double> valorAcrescimo;
    public static volatile SingularAttribute<GuiasEntity, Double> valorCobrado;
    public static volatile SingularAttribute<GuiasEntity, Double> valorDeducoes;
    public static volatile SingularAttribute<GuiasEntity, String> codigoNumerico;
    public static volatile SingularAttribute<GuiasEntity, String> caminhoPDF;
    public static volatile SingularAttribute<GuiasEntity, UploadStatus> status;
    public static volatile SingularAttribute<GuiasEntity, MensagemEntity> mensagem;
    public static volatile SingularAttribute<GuiasEntity, UploadEntity> upload;
    public static volatile SingularAttribute<GuiasEntity, String> indBaixado;
    public static volatile SingularAttribute<GuiasEntity, String> indIntegrado;
    public static volatile SingularAttribute<GuiasEntity, String> protocoloRecepcao;

    public static final String ID = "id";
    public static final String ARRECADADOR = "arrecadador";
    public static final String ESTABELECIMENTO = "estabelecimento";
    public static final String NUMERO_GUIA = "numeroGuia";
    public static final String CADASTRO = "cadastro";
    public static final String DATA_DOCUMENTO = "dataDocumento";
    public static final String DATA_VENCIMENTO = "dataVencimento";
    public static final String DATA_PROCESSAMENTO = "dataProcessamento";
    public static final String DATA_UPLOAD = "dataUpload";
    public static final String IMPOSTO_INFO = "impostoInfo";
    public static final String VLR_DOCUMENTO = "valorDocumento";
    public static final String VLR_JUROS = "valorJuros";
    public static final String VLR_RECEITA = "valorReceita";
    public static final String VLR_MULTA = "valorMulta";
    public static final String VLR_ACRESCIMO = "valorAcrescimo";
    public static final String VLR_COBRADO = "valorCobrado";
    public static final String VLR_DEDUCOES = "valorDeducoes";
    public static final String CODIGO_NUMERICO = "codigoNumerico";
    public static final String CAMINHO_PDF = "caminhoPDF";
    public static final String STATUS = "status";
    public static final String MENSAGEM = "mensagem";
    public static final String UPLOAD = "upload";
    public static final String IND_BAIXADO = "indBaixado";
    public static final String IND_INTEGRADO = "indIntegrado";
    public static final String PROTOCOLO_RECEPCAO = "protocoloRecepcao";
}

