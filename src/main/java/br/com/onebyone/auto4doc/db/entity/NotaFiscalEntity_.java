package br.com.onebyone.auto4doc.db.entity;

import javax.annotation.processing.Generated;
import javax.persistence.metamodel.SingularAttribute;
import javax.persistence.metamodel.StaticMetamodel;
import java.time.LocalDate;

@Generated(value = "org.hibernate.jpamodelgen.JPAMetaModelEntityProcessor")
@StaticMetamodel(NFSeEntity.class)
public class NotaFiscalEntity_ {
    public static volatile SingularAttribute<NFSeEntity, Long> id;
    public static volatile SingularAttribute<NFSeEntity, EstabelecimentoEntity> estabelecimento;
    public static volatile SingularAttribute<NFSeEntity, PrestadorEntity> prestador;
    public static volatile SingularAttribute<NFSeEntity, Long> numeroNota;
    public static volatile SingularAttribute<NFSeEntity, String> serie;
    public static volatile SingularAttribute<NFSeEntity, Double> valorNota;
    public static volatile SingularAttribute<NFSeEntity, Double> deducao;
    public static volatile SingularAttribute<NFSeEntity, Double> valorServico;
    public static volatile SingularAttribute<NFSeEntity, LocalDate> dhEmissao;
    public static volatile SingularAttribute<NFSeEntity, String> descricao;
    public static volatile SingularAttribute<NFSeEntity, Double> codigoServico;
    public static volatile SingularAttribute<NFSeEntity, String> cancelada;
    public static volatile SingularAttribute<NFSeEntity, String> issRetido;
    public static volatile SingularAttribute<NFSeEntity, Double> aliqIss;
    public static volatile SingularAttribute<NFSeEntity, Double> valorIss;
    public static volatile SingularAttribute<NFSeEntity, Double> valorPis;
    public static volatile SingularAttribute<NFSeEntity, Double> valorCofins;
    public static volatile SingularAttribute<NFSeEntity, Double> valorCsll;
    public static volatile SingularAttribute<NFSeEntity, Double> valorIrrf;
    public static volatile SingularAttribute<NFSeEntity, Double> valorInss;
    public static volatile SingularAttribute<NFSeEntity, String> serieRps;
    public static volatile SingularAttribute<NFSeEntity, Integer> rps;
    public static volatile SingularAttribute<NFSeEntity, String> codigoVerificacao;
    public static volatile SingularAttribute<NFSeEntity, String> arquivoPDF;

}
