package br.com.onebyone.auto4doc.model;

import br.com.onebyone.auto4doc.model.transformation.DestinationModel;
import br.com.onebyone.auto4doc.util.SheetColumnName;
import br.com.onebyone.auto4doc.util.SheetName;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@ToString
@Builder
@SheetName(name = "Guias")
public class GuiasFlatDTO implements DestinationModel {
    @SheetColumnName(name = "ID")
    private Long id;

    @SheetColumnName(name = "Contribuinte")
    private String estabelecimento;

    @SheetColumnName(name = "Arrecadador")
    private String arrecadador;

    @SheetColumnName(name = "Número da Guia")
    private String numeroGuia;

    @SheetColumnName(name = "Cadastro")
    private String cadastro;

    @SheetColumnName(name = "Data do Documento", datePattern = "yyyy-MM-dd")
    private LocalDate dataDocumento;

    @SheetColumnName(name = "Data do Vencimento", datePattern = "yyyy-MM-dd")
    private LocalDate dataVencimento;

    @SheetColumnName(name = "Imposto")
    private String impostoInfo;

    @SheetColumnName(name = "Valor do Documento")
    private double valorDocumento;

    @SheetColumnName(name = "Valor Receita")
    private double valorReceita;

    @SheetColumnName(name = "Valor Juros")
    private double valorJuros;

    @SheetColumnName(name = "Valor da Multa")
    private double valorMulta;

    @SheetColumnName(name = "Valor Acréscimo")
    private double valorAcrescimo;

    @SheetColumnName(name = "Valor Deduções")
    private double valorDeducoes;

    @SheetColumnName(name = "Valor Cobrado")
    private double valorCobrado;

    @SheetColumnName(name = "Código Numerico")
    private String codigoNumerico;

    @SheetColumnName(name = "Modificar?")
    private String modificar;

    @SheetColumnName(name = "Status")
    private String status;

    @SheetColumnName(name = "Codigo mensagem")
    private String mensagemCodigo;

    @SheetColumnName(name = "Descrição mensagem")
    private String mensagemDescricao;

    @SheetColumnName(name = "Protocolo recepção")
    private String protocoloRecepcao;

    @SheetColumnName(name = "Baixado")
    private String indBaixado;

    @SheetColumnName(name = "Integrado")
    private String indIntegrado;
}
