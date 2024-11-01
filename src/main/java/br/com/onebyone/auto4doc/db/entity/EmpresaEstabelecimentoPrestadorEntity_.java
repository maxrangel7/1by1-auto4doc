package br.com.onebyone.auto4doc.db.entity;

import javax.annotation.processing.Generated;
import javax.persistence.metamodel.SingularAttribute;
import javax.persistence.metamodel.StaticMetamodel;

@Generated(value = "org.hibernate.jpamodelgen.JPAMetaModelEntityProcessor")
@StaticMetamodel(EmpresaEstabelecimentoPrestadorEntity.class)
public class EmpresaEstabelecimentoPrestadorEntity_ {
    public static volatile SingularAttribute<NFSeEntity, String> id;
    public static volatile SingularAttribute<NFSeEntity, String> empresa;
    public static volatile SingularAttribute<NFSeEntity, String> estabelecimento;
    public static volatile SingularAttribute<NFSeEntity, String> prestador;
    public static volatile SingularAttribute<NFSeEntity, Boolean> uploadBloqueado;

    public static final String ID = "id";
    public static final String EMPRESA = "empresa";
    public static final String ESTABELECIMENTO = "estabelecimento";
    public static final String PRESTADOR = "prestador";
    public static final String UPLOAD_BLOQUEADO = "uploadBloqueado";
}
