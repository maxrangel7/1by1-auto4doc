package br.com.onebyone.auto4doc.db.entity;

import br.com.onebyone.auto4doc.db.model.UploadStatus;

import javax.annotation.processing.Generated;
import javax.persistence.metamodel.SingularAttribute;
import javax.persistence.metamodel.StaticMetamodel;
import java.time.LocalDateTime;

@Generated(value = "org.hibernate.jpamodelgen.JPAMetaModelEntityProcessor")
@StaticMetamodel(NFSeEntity.class)
public class NFSeEntity_ {
    public static volatile SingularAttribute<NFSeEntity, Long> id;
    public static volatile SingularAttribute<NFSeEntity, String> estabelecimento;
    public static volatile SingularAttribute<NFSeEntity, String> prestador;
    public static volatile SingularAttribute<NFSeEntity, String> servico;
    public static volatile SingularAttribute<NFSeEntity, String> servicoLC116;
    public static volatile SingularAttribute<NFSeEntity, String> numeroNota;
    public static volatile SingularAttribute<NFSeEntity, String> serie;
    public static volatile SingularAttribute<NFSeEntity, LocalDateTime> dhPrevisaoPagamento;
    public static volatile SingularAttribute<NFSeEntity, LocalDateTime> dhEmissao;
    public static volatile SingularAttribute<NFSeEntity, LocalDateTime> dhRecepcao;
    public static volatile SingularAttribute<NFSeEntity, LocalDateTime> dhUltimaAlteracaoPrestador;
    public static volatile SingularAttribute<NFSeEntity, Double> valorDeducao;
    public static volatile SingularAttribute<NFSeEntity, Double> valorServico;
    public static volatile SingularAttribute<NFSeEntity, Double> valorNota;
    public static volatile SingularAttribute<NFSeEntity, String> descricao;
    public static volatile SingularAttribute<NFSeEntity, String> formaPagamento;
    public static volatile SingularAttribute<NFSeEntity, String> cancelada;
    public static volatile SingularAttribute<NFSeEntity, String> issRetido;
    public static volatile SingularAttribute<NFSeEntity, Double> aliqIss;
    public static volatile SingularAttribute<NFSeEntity, Double> valorIss;
    public static volatile SingularAttribute<NFSeEntity, Double> valorPis;
    public static volatile SingularAttribute<NFSeEntity, Double> valorCofins;
    public static volatile SingularAttribute<NFSeEntity, Double> valorCsll;
    public static volatile SingularAttribute<NFSeEntity, Double> valorIrrf;
    public static volatile SingularAttribute<NFSeEntity, Double> valorInss;
    public static volatile SingularAttribute<NFSeEntity, Double> valorIbs;
    public static volatile SingularAttribute<NFSeEntity, Double> valorCbs;
    public static volatile SingularAttribute<NFSeEntity, String> rpsSerie;
    public static volatile SingularAttribute<NFSeEntity, Integer> rpsNumero;
    public static volatile SingularAttribute<NFSeEntity, String> codigoVerificacao;
    public static volatile SingularAttribute<NFSeEntity, String> caminhoPDF;
    public static volatile SingularAttribute<NFSeEntity, UploadStatus> status;
    public static volatile SingularAttribute<NFSeEntity, MensagemEntity> mensagem;
    public static volatile SingularAttribute<NFSeEntity, String> observacao;
    public static volatile SingularAttribute<NFSeEntity, UploadEntity> upload;
    public static volatile SingularAttribute<NFSeEntity, MunicipioEntity> municipio;
    public static volatile SingularAttribute<NFSeEntity, String> ordemServico;
    public static volatile SingularAttribute<NFSeEntity, String> ordemServicoLinha;
    public static volatile SingularAttribute<NFSeEntity, String> indBaixado;
    public static volatile SingularAttribute<NFSeEntity, String> indIntegrado;
    public static volatile SingularAttribute<NFSeEntity, String> protocoloRecepcao;
    public static volatile SingularAttribute<NFSeEntity, String> indPossuiCce;

    public static final String ID = "id";
    public static final String ESTABELECIMENTO = "estabelecimento";
    public static final String PRESTADOR = "prestador";
    public static final String SERVICO = "servico";
    public static final String SERVICO_LC116 = "servicoLC116";
    public static final String NUMERO_NOTA = "numeroNota";
    public static final String SERIE = "serie";
    public static final String DH_PREVISAO_PAGAMENTO = "dhPrevisaoPagamento";
    public static final String DH_EMISSAO = "dhEmissao";
    public static final String DH_RECEPCAO = "dhRecepcao";
    public static final String DH_ULTIMA_ALTERACAO_PRESTADOR = "dhUltimaAlteracaoPrestador";
    public static final String VLR_DEDUCAO = "valorDeducao";
    public static final String VLR_SERVICO = "valorServico";
    public static final String VLR_NOTA = "valorNota";
    public static final String DESCRICAO = "descricao";
    public static final String FORMA_PAGAMENTO = "formaPagamento";
    public static final String CANCELADA = "cancelada";
    public static final String ISS_RETIDO = "issRetido";
    public static final String ALIQ_ISS = "aliqIss";
    public static final String VLR_ISS = "valorIss";
    public static final String VLR_PIS = "valorPis";
    public static final String VLR_COFINS = "valorCofins";
    public static final String VLR_CSLL = "valorCsll";
    public static final String VLR_IRRF = "valorIrrf";
    public static final String VLR_INSS = "valorInss";
    public static final String VLR_IBS = "valorIbs";
    public static final String VLR_CBS = "valorCbs";
    public static final String RPS_SERIE = "rpsSerie";
    public static final String RPS_NUMERO = "rpsNumero";
    public static final String CODIGO_VERIFICACAO = "codigoVerificacao";
    public static final String CAMINHO_PDF = "caminhoPDF";
    public static final String STATUS = "status";
    public static final String MENSAGEM = "mensagem";
    public static final String OBSERVACAO = "observacao";
    public static final String UPLOAD = "upload";
    public static final String CODIGO_MUNICIPIO = "municipio";
    public static final String ORDEM_SERVICO = "ordemServico";
    public static final String ORDEM_SERVICO_LINHA = "ordemServicoLinha";
    public static final String IND_BAIXADO = "indBaixado";
    public static final String IND_INTEGRADO = "indIntegrado";
    public static final String PROTOCOLO_RECEPCAO = "protocoloRecepcao";
    public static final String IND_POSSUI_CCE = "indPossuiCce";
}

