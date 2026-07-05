package br.com.onebyone.auto4doc.model;

import br.com.onebyone.auto4doc.model.transformation.DestinationModel;
import br.com.onebyone.auto4doc.util.SheetColumnName;
import br.com.onebyone.auto4doc.util.SheetName;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@ToString
@Builder
@SheetName(name = "Fatura")
public class FaturaResponseDTO implements DestinationModel {
    @SheetColumnName(name = "ID")
    private Long id;

    @SheetColumnName(name = "Fornecedor")
    private String fornecedor;

    @SheetColumnName(name = "Cliente")
    private String estabelecimento;

    @SheetColumnName(name = "Número da Fatura")
    private String numeroFatura;

    @SheetColumnName(name = "Data Emissão", datePattern = "yyyy-MM-dd")
    private LocalDate dataEmissao;

    @SheetColumnName(name = "Data do Vencimento", datePattern = "yyyy-MM-dd")
    private LocalDate dataVencimento;

    @SheetColumnName(name = "Valor Total")
    private double valorTotal;

    @SheetColumnName(name = "Valor Bruto")
    private double valorBruto;

    @SheetColumnName(name = "Valor do Desconto")
    private double desconto;

    @SheetColumnName(name = "Status")
    private String status;

    @SheetColumnName(name = "Protocolo recepção")
    private String protocoloRecepcao;

    @SheetColumnName(name = "Codigo mensagem")
    private String mensagemCodigo;

    @SheetColumnName(name = "Descrição mensagem")
    private String mensagemDescricao;

    @SheetColumnName(name = "Modificar?")
    private String modificar;

    @SheetColumnName(name = "Baixado")
    private String indBaixado;

    @SheetColumnName(name = "Integrado")
    private String indIntegrado;
}
