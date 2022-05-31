package br.com.onebyone.auto4doc.db.entity;

import javax.annotation.processing.Generated;
import javax.persistence.metamodel.ListAttribute;
import javax.persistence.metamodel.SingularAttribute;
import javax.persistence.metamodel.StaticMetamodel;

@Generated(value = "org.hibernate.jpamodelgen.JPAMetaModelEntityProcessor")
@StaticMetamodel(EmpresaEntity.class)
public class EmpresaEntity_ {
    public static volatile SingularAttribute<EmpresaEntity, String> cnpjCpfEmp;
    public static volatile SingularAttribute<EmpresaEntity, String> nome;
    public static volatile ListAttribute<EmpresaEntity, EstabelecimentoEntity> estabelecimentos;
    public static volatile ListAttribute<EmpresaEntity, PrestadorEntity> prestadores;
    public static volatile ListAttribute<EmpresaEntity, NotaFiscalEntity> notas;
}
