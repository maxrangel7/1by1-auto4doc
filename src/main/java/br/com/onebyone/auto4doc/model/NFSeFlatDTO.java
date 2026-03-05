package br.com.onebyone.auto4doc.model;

import br.com.onebyone.auto4doc.model.transformation.DestinationModel;
import br.com.onebyone.auto4doc.util.SheetColumnName;
import br.com.onebyone.auto4doc.util.SheetName;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDateTime;

@Getter
@Setter
@ToString
@Builder
@SheetName(name = "NFS-e")
public class NFSeFlatDTO implements DestinationModel {
    @SheetColumnName(name = "ID")
    private Long id;

    @SheetColumnName(name = "Tomador")
    private String estabelecimento;

    @SheetColumnName(name = "Prestador")
    private String prestador;

    @SheetColumnName(name = "Número da Nota")
    private String numeroNota;

    @SheetColumnName(name = "Série")
    private String serie;

    @SheetColumnName(name = "Data/Hora Emissão", datePattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime dhEmissao;

    @SheetColumnName(name = "Data/Hora Recepção", datePattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime dhRecepcao;

    @SheetColumnName(name = "Descrição")
    private String descricao;

    @SheetColumnName(name = "Forma de Pagamento")
    private String formaPagamento;

    @SheetColumnName(name = "Cancelada")
    private String cancelada;

    @SheetColumnName(name = "ISS Retido")
    private String issRetido;

    @SheetColumnName(name = "Codigo servico")
    private String servico;

    @SheetColumnName(name = "Codigo servico LC116")
    private String servicoLC116;

    @SheetColumnName(name = "Valor Serviço")
    private double valorServico;

    @SheetColumnName(name = "Valor Nota")
    private double valorNota;

    @SheetColumnName(name = "Valor Dedução")
    private double valorDeducao;

    @SheetColumnName(name = "Alíquota ISS")
    private double aliqIss;

    @SheetColumnName(name = "Valor ISS")
    private double valorIss;

    @SheetColumnName(name = "Valor PIS")
    private double valorPis;

    @SheetColumnName(name = "Valor COFINS")
    private double valorCofins;

    @SheetColumnName(name = "Valor CSLL")
    private double valorCsll;

    @SheetColumnName(name = "Valor IRRF")
    private double valorIrrf;

    @SheetColumnName(name = "Valor INSS")
    private double valorInss;

    @SheetColumnName(name = "Valor PCC")
    private double valorPcc;

    @SheetColumnName(name = "Valor CBS")
    private double valorCbs;

    @SheetColumnName(name = "Valor IBS")
    private double valorIbs;

    @SheetColumnName(name = "RPS Série")
    private String rpsSerie;

    @SheetColumnName(name = "RPS Número")
    private String rpsNumero;

    @SheetColumnName(name = "Código de Verificação")
    private String codigoVerificacao;

    @SheetColumnName(name = "Codigo município")
    private String municipioCodigo;

    @SheetColumnName(name = "Município")
    private String municipioNome;

    @SheetColumnName(name = "UF")
    private String municipioUF;

    @SheetColumnName(name = "Protocolo recepção")
    private String protocoloRecepcao;

    @SheetColumnName(name = "Modificar?")
    private String modificar;

    @SheetColumnName(name = "Ordem servico")
    private String ordemServico;

    @SheetColumnName(name = "Ordem servico linha")
    private String ordemServicoLinha;

    @SheetColumnName(name = "Status")
    private String status;

    @SheetColumnName(name = "Codigo mensagem")
    private String mensagemCodigo;

    @SheetColumnName(name = "Descrição mensagem")
    private String mensagemDescricao;

    @SheetColumnName(name = "Observação")
    private String observacao;

    @SheetColumnName(name = "Data Previsão de Pagamento", datePattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime dhPrevisaoPagamento;

    @SheetColumnName(name = "Baixado")
    private String indBaixado;

    @SheetColumnName(name = "Integrado")
    private String indIntegrado;
}
