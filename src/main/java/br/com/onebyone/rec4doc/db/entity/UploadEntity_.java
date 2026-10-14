package br.com.onebyone.rec4doc.db.entity;

import br.com.onebyone.rec4doc.db.model.UploadStatus;

import javax.annotation.processing.Generated;
import javax.persistence.metamodel.SingularAttribute;
import javax.persistence.metamodel.StaticMetamodel;
import java.time.LocalDateTime;
import java.util.UUID;

@Generated(value = "org.hibernate.jpamodelgen.JPAMetaModelEntityProcessor")
@StaticMetamodel(UploadEntity.class)
public class UploadEntity_ {
    public static volatile SingularAttribute<UploadEntity, UUID> id;
    public static volatile SingularAttribute<UploadEntity, String> nomeArquivo;
    public static volatile SingularAttribute<UploadEntity, LocalDateTime> dataEnvio;
    public static volatile SingularAttribute<UploadEntity, UploadStatus> situacao;
    public static volatile SingularAttribute<UploadEntity, String> razaoSocial;
    public static volatile SingularAttribute<UploadEntity, AgenteEntity> agente;
    public static volatile SingularAttribute<UploadEntity, EstabelecimentoEntity> cliente;
    public static volatile SingularAttribute<UploadEntity, String> numeroNota;
    public static volatile SingularAttribute<UploadEntity, String> serieNota;
    public static volatile SingularAttribute<UploadEntity, LocalDateTime> dataEmissao;
    public static volatile SingularAttribute<UploadEntity, String> observacao;
    public static volatile SingularAttribute<UploadEntity, MensagemEntity> mensagem;
    public static volatile SingularAttribute<UploadEntity, String> protocolo;
    public static volatile SingularAttribute<UploadEntity, UsuarioEntity> usuario;
    public static volatile SingularAttribute<UploadEntity, LocalDateTime> dhPrevisaoPagamento;
    public static volatile SingularAttribute<UploadEntity, String> ordemServico;
    public static volatile SingularAttribute<UploadEntity, String> ordemServicoLinha;
    public static volatile SingularAttribute<UploadEntity, Boolean> editable;
    public static volatile SingularAttribute<UploadEntity, String> indEditar;
    public static volatile SingularAttribute<UploadEntity, String> indExcluir;
    public static volatile SingularAttribute<UploadEntity, String> tipoDoc;


    public static final String ID = "id";
    public static final String NOME_ARQUIVO = "nomeArquivo";
    public static final String DATA_ENVIO = "dataEnvio";
    public static final String SITUACAO = "situacao";
    public static final String RAZAO_SOCIAL = "razaoSocial";
    public static final String AGENTE = "agente";
    public static final String CLIENTE = "cliente";
    public static final String NUMERO_NOTA ="numeroNota";
    public static final String SERIE_NOTA = "serieNota";
    public static final String DATA_EMISSAO = "dataEmissao";
    public static final String OBSERVACAO = "observacao";
    public static final String MENSAGEM = "mensagem";
    public static final String PROTOCOLO = "protocolo";
    public static final String USUARIO = "usuario";
    public static final String DH_PREVISAO_PAGAMENTO = "dhPrevisaoPagamento";
    public static final String ORDEM_SERVICO = "ordemServico";
    public static final String ORDEM_SERVICO_LINHA = "ordemServicoLinha";
    public static final String EDITABLE = "editable";
    public static final String IND_EDITAR = "indEditar";
    public static final String TIPO_DOC = "tipoDoc";
}

