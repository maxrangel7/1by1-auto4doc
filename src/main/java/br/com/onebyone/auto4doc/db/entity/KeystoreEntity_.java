package br.com.onebyone.auto4doc.db.entity;

import br.com.onebyone.auto4doc.db.model.UploadStatus;

import javax.annotation.processing.Generated;
import javax.persistence.metamodel.SingularAttribute;
import javax.persistence.metamodel.StaticMetamodel;
import java.time.LocalDateTime;

@Generated(value = "org.hibernate.jpamodelgen.JPAMetaModelEntityProcessor")
@StaticMetamodel(KeystoreEntity.class)
public class KeystoreEntity_ {
    public static volatile SingularAttribute<KeystoreEntity, String> empresaId;
    public static volatile SingularAttribute<KeystoreEntity, String> nomeAquivo;
    public static volatile SingularAttribute<KeystoreEntity, String> senha;
    public static volatile SingularAttribute<KeystoreEntity, String> caminho;
    public static volatile SingularAttribute<KeystoreEntity, LocalDateTime> dhUltimaAtualizacao;
    public static volatile SingularAttribute<KeystoreEntity, Integer> diasAviso;
    public static volatile SingularAttribute<KeystoreEntity, String> emailsNotificacao;

    public static final String EMPRESA_ID = "empresaId";
    public static final String NOME_ARQUIVO = "nomeArquivo";
    public static final String SENHA = "senha";
    public static final String CAMINHO = "caminho";
    public static final String ULTIMA_ATUALIZACAO = "dhUltimaAtualizacao";
    public static final String DIAS_AVISO = "diasAviso";
    public static final String EMAILS_NOTIFICACAO = "emailsNotificacao";
}

