package br.com.onebyone.auto4doc.model;

import br.com.onebyone.auto4doc.model.transformation.DestinationModel;
import br.com.onebyone.auto4doc.util.SheetColumnName;
import br.com.onebyone.auto4doc.util.SheetName;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@ToString
@Builder
@SheetName(name = "Nota de Cobrança")
public class NotaCobrancaResponseDTO implements DestinationModel {
    @SheetColumnName(name = "ID")
    private Long id;

    @SheetColumnName(name = "Fornecedor")
    private String fornecedor;

    @SheetColumnName(name = "Cliente")
    private String estabelecimento;

    @SheetColumnName(name = "Número da Nota")
    private String numeroNota;

    @SheetColumnName(name = "Data Emissão", datePattern = "yyyy-MM-dd")
    private LocalDate dataEmissao;

    @SheetColumnName(name = "Data do Vencimento", datePattern = "yyyy-MM-dd")
    private LocalDate dataVencimento;

    @SheetColumnName(name = "Valor Total")
    private double valorTotal;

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

    @SheetColumnName(name = "Pedido Cliente")
    private String pedidoCliente;

    @SheetColumnName(name = "Periodo Inicial", datePattern = "yyyy-MM-dd")
    private LocalDate periodoInicial;

    @SheetColumnName(name = "Periodo Final", datePattern = "yyyy-MM-dd")
    private LocalDate periodoFinal;

    @SheetColumnName(name = "Numero Contrato")
    private String numeroContrato;

    @SheetColumnName(name = "Itens")
    private List<NotaCobrancaItemDTO> itens;
}
