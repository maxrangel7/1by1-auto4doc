package br.com.onebyone.rec4doc.model;

import br.com.onebyone.rec4doc.model.transformation.DestinationModel;
import br.com.onebyone.rec4doc.util.SheetColumnName;
import br.com.onebyone.rec4doc.util.SheetName;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@ToString
@Builder
@SheetName(name = "NFS-e")
public class UploadDTO implements DestinationModel {
    @SheetColumnName(name = "Identificador")
    private UUID id;

    @SheetColumnName(name = "Arquivo")
    private String nomeArquivo;

    @SheetColumnName(name = "Data/Hora Recepção", datePattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime dataEnvio;

    @SheetColumnName(name = "Status")
    private String situacao;

    @SheetColumnName(name = "CNPJ cliente")
    private String cnpjCliente;

    @SheetColumnName(name = "Nome cliente")
    private String nomeCliente;

    @SheetColumnName(name = "Codigo agente")
    private String codigoAgente;

    @SheetColumnName(name = "Nome agente")
    private String nomeAgente;

    @SheetColumnName(name = "Número")
    private String numeroNota;

    @SheetColumnName(name = "Série")
    private String serieNota;

    @SheetColumnName(name = "Data/Hora Emissão", datePattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime dataEmissao;

    @SheetColumnName(name = "Data Previsão de Pagamento", datePattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime dhPrevisaoPagamento;

    @SheetColumnName(name = "Pedido")
    private String ordemServico;

    @SheetColumnName(name = "Observação")
    private String observacao;

    @SheetColumnName(name = "Mensagem")
    private MensagemDTO mensagem;

    private String tipoDoc;

    @SheetColumnName(name = "Protocolo")
    private String protocolo;

    private String indEditar;

    private String indExcluir;
}