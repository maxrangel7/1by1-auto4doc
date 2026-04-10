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
@SheetName(name = "Boleto")
public class BoletoFlatDTO implements DestinationModel {
    @SheetColumnName(name = "ID")
    private Long id;

    @SheetColumnName(name = "Pagador")
    private String estabelecimento;

    @SheetColumnName(name = "Beneficiario")
    private String beneficiario;

    @SheetColumnName(name = "Nosso Número")
    private String nossoNumero;

    @SheetColumnName(name = "Número do Documento")
    private String numeroDocumento;

    @SheetColumnName(name = "Espécie do Documento")
    private String especieDocumento;

    @SheetColumnName(name = "Espécie da Moeda")
    private String especieMoeda;

    @SheetColumnName(name = "Data do Documento", datePattern = "yyyy-MM-dd")
    private LocalDate dataDocumento;

    @SheetColumnName(name = "Data do Vencimento", datePattern = "yyyy-MM-dd")
    private LocalDate dataVencimento;

    @SheetColumnName(name = "Data do Processamento", datePattern = "yyyy-MM-dd")
    private LocalDate dataProcessamento;

    @SheetColumnName(name = "Valor do Documento")
    private double valorDocumento;

    @SheetColumnName(name = "Valor Cobrado")
    private double valorCobrado;

    @SheetColumnName(name = "Valor Dedução")
    private double valorDeducao;

    @SheetColumnName(name = "Valor do Desconto")
    private double valorDesconto;

    @SheetColumnName(name = "Valor da Multa")
    private double valorMulta;

    @SheetColumnName(name = "Valor Acréscimo")
    private double valorAcrescimo;

    @SheetColumnName(name = "Código de Barras")
    private String codigoBarras;

    @SheetColumnName(name = "Aceite")
    private String aceite;

    @SheetColumnName(name = "Carteira")
    private String carteira;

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
