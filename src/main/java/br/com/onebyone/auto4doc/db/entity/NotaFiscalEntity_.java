package br.com.onebyone.auto4doc.db.entity;

import javax.annotation.processing.Generated;
import javax.persistence.metamodel.SingularAttribute;
import javax.persistence.metamodel.StaticMetamodel;
import java.time.LocalDate;

@Generated(value = "org.hibernate.jpamodelgen.JPAMetaModelEntityProcessor")
@StaticMetamodel(NotaFiscalEntity.class)
public class NotaFiscalEntity_ {
    public static volatile SingularAttribute<NotaFiscalEntity, Long> idNota;
    public static volatile SingularAttribute<NotaFiscalEntity, EmpresaEntity> empresa;
    public static volatile SingularAttribute<NotaFiscalEntity, EstabelecimentoEntity> estabelecimento;
    public static volatile SingularAttribute<NotaFiscalEntity, PrestadorEntity> prestador;
    public static volatile SingularAttribute<NotaFiscalEntity, Long> numeroNota;
    public static volatile SingularAttribute<NotaFiscalEntity, String> serie;
    public static volatile SingularAttribute<NotaFiscalEntity, Double> deducao;
    public static volatile SingularAttribute<NotaFiscalEntity, Double> valorServico;
    public static volatile SingularAttribute<NotaFiscalEntity, LocalDate> dhEmissao;
    public static volatile SingularAttribute<NotaFiscalEntity, String> descricao;
    public static volatile SingularAttribute<NotaFiscalEntity, Double> codigoServico;
    public static volatile SingularAttribute<NotaFiscalEntity, String> cancelada;
    public static volatile SingularAttribute<NotaFiscalEntity, String> issRetido;
    public static volatile SingularAttribute<NotaFiscalEntity, Double> aliqIss;
    public static volatile SingularAttribute<NotaFiscalEntity, Double> valorIss;
    public static volatile SingularAttribute<NotaFiscalEntity, Double> valorPis;
    public static volatile SingularAttribute<NotaFiscalEntity, Double> valorCofins;
    public static volatile SingularAttribute<NotaFiscalEntity, Double> valorCsll;
    public static volatile SingularAttribute<NotaFiscalEntity, Double> valorIrrf;
    public static volatile SingularAttribute<NotaFiscalEntity, Double> valorInss;
    public static volatile SingularAttribute<NotaFiscalEntity, String> serieRps;
    public static volatile SingularAttribute<NotaFiscalEntity, Integer> rps;
    public static volatile SingularAttribute<NotaFiscalEntity, String> codigoVerificacao;
    public static volatile SingularAttribute<NotaFiscalEntity, String> arquivoPDF;

}
