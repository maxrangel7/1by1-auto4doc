package br.com.onebyone.auto4doc.db.entity;

import javax.annotation.processing.Generated;
import javax.persistence.metamodel.ListAttribute;
import javax.persistence.metamodel.SingularAttribute;
import javax.persistence.metamodel.StaticMetamodel;

@Generated(value = "org.hibernate.jpamodelgen.JPAMetaModelEntityProcessor")
@StaticMetamodel(PrestadorEntity.class)
public class PrestadorEntity_ {
    public static volatile SingularAttribute<PrestadorEntity, String> cnpjCpfPrest;
    public static volatile SingularAttribute<PrestadorEntity, String> nome;
    public static volatile ListAttribute<PrestadorEntity, NotaFiscalEntity> notas;
}
