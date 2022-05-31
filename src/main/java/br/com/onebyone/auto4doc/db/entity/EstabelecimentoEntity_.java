package br.com.onebyone.auto4doc.db.entity;

import javax.annotation.processing.Generated;
import javax.persistence.metamodel.ListAttribute;
import javax.persistence.metamodel.SingularAttribute;
import javax.persistence.metamodel.StaticMetamodel;

@Generated(value = "org.hibernate.jpamodelgen.JPAMetaModelEntityProcessor")
@StaticMetamodel(EstabelecimentoEntity.class)
public class EstabelecimentoEntity_ {
    public static volatile SingularAttribute<EstabelecimentoEntity, String> cnpjCpfEst;
    public static volatile SingularAttribute<EstabelecimentoEntity, String> nome;
    public static volatile ListAttribute<EstabelecimentoEntity, NotaFiscalEntity> notas;
}
