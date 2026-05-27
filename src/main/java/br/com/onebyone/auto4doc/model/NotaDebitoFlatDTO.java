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
@SheetName(name = "Nota Debito")
public class NotaDebitoFlatDTO implements DestinationModel {
    @SheetColumnName(name = "ID")
    private Long id;

    @SheetColumnName(name = "Estabelecimento")
    private String estabelecimento;

    @SheetColumnName(name = "Fornecedor")
    private String fornecedor;

    @SheetColumnName(name = "Número da Nota")
    private String numero;

    @SheetColumnName(name = "Data Emissão", datePattern = "yyyy-MM-dd")
    private LocalDate dataEmissao;

    @SheetColumnName(name = "Data do Vencimento", datePattern = "yyyy-MM-dd")
    private LocalDate dataVencimento;

    @SheetColumnName(name = "Valor da Nota")
    private double valorND;

    @SheetColumnName(name = "Requisitante")
    private String indRequisitante;

    @SheetColumnName(name = "Aprovador")
    private String indAprovador;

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
