package br.com.onebyone.auto4doc.db.entity;

import javax.annotation.processing.Generated;
import javax.persistence.metamodel.SingularAttribute;
import javax.persistence.metamodel.StaticMetamodel;

@Generated(value = "org.hibernate.jpamodelgen.JPAMetaModelEntityProcessor")
@StaticMetamodel(UploadEntity.class)
public class UsuarioPorEmpresaEntity_ {
    public static volatile SingularAttribute<UsuarioPorEmpresaEntity, Long> rownum;
    public static volatile SingularAttribute<UsuarioPorEmpresaEntity, String> id;
    public static volatile SingularAttribute<UsuarioPorEmpresaEntity, String> email;
    public static volatile SingularAttribute<UsuarioPorEmpresaEntity, String> nome;
    public static volatile SingularAttribute<UsuarioPorEmpresaEntity, String> perfil;
    public static volatile SingularAttribute<UsuarioPorEmpresaEntity, String> empresa;
    public static volatile SingularAttribute<UsuarioPorEmpresaEntity, Boolean> notifica;
    public static volatile SingularAttribute<UsuarioPorEmpresaEntity, Boolean> ativo;

    public static final String ROWNUM = "rownum";
    public static final String ID_USUARIO = "id";
    public static final String EMAIL = "email";
    public static final String NOME = "nome";
    public static final String PERFIL = "perfil";
    public static final String EMPRESA = "empresa";
    public static final String NOTIFICA = "notifica";
    public static final String ATIVO = "ativo";
}

