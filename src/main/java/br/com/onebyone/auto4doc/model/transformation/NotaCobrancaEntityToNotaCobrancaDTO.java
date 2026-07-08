package br.com.onebyone.auto4doc.model.transformation;

import br.com.onebyone.auto4doc.db.entity.NotaCobrancaEntity;
import br.com.onebyone.auto4doc.db.entity.NotaCobrancaItemEntity;
import br.com.onebyone.auto4doc.model.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class NotaCobrancaEntityToNotaCobrancaDTO implements ModelTransformer<NotaCobrancaEntity, NotaCobrancaDTO> {
    public static final String ERR_MSG_SRC_REQUIRED =
            "Source is required. Please call method 'from(SourceModel)' before calling transform().";

    public static final String FORMAT_DATE_DEFAULT = "yyyy-MM-dd";

    @Override
    public NotaCobrancaDTO transform(NotaCobrancaEntity source) {
        return transform(source, Collections.emptyList());
    }

    public NotaCobrancaDTO transform(NotaCobrancaEntity source, List<NotaCobrancaItemEntity> itens) {
        if (source == null) {
            throw new NullPointerException(ERR_MSG_SRC_REQUIRED);
        }

        MensagemDTO mensagemDTO;
        if (source.getMensagem() != null) {
            mensagemDTO = MensagemDTO
                    .builder()
                    .codigo(source.getMensagem().getCodigo())
                    .descricao(source.getMensagem().getDescricao())
                    .build();
        } else {
            mensagemDTO = null;
        }

        List<NotaCobrancaItemXmlDTO> itensDto = itens == null ? Collections.emptyList() : itens.stream()
                .map(item -> NotaCobrancaItemXmlDTO.builder()
                        .numeroItem(item.getNumeroItem())
                        .descricao(item.getDescricao())
                        .quantidade(item.getQuantidade())
                        .valorUnitario(item.getValorUnitario())
                        .valorTotal(item.getValorTotal())
                        .build())
                .collect(Collectors.toList());

        return NotaCobrancaDTO
                .builder()
                .id(source.getId())
                .fornecedor(FornecedorDTO
                        .builder()
                        .cpf_cnpj(source.getFornecedor())
                        .nome(source.getUpload().getAgente().getNome())
                        .build())
                .cliente(ClienteDTO
                        .builder()
                        .cpf_cnpj(source.getEstabelecimento())
                        .nome(source.getUpload().getCliente().getNome())
                        .build())
                .numeroNota(source.getNumeroNota())
                .dataEmissao(formatDate(source.getDataEmissao(), FORMAT_DATE_DEFAULT))
                .dataVencimento(formatDate(source.getDataVencimento(), FORMAT_DATE_DEFAULT))
                .valorTotal(source.getValorTotal())
                .caminhoPDF(source.getCaminhoPDF())
                .protocoloRecepcao(source.getProtocoloRecepcao())
                .status(source.getStatus() != null ? source.getStatus().getLabel() : null)
                .mensagem(mensagemDTO)
                .pedidoCliente(source.getPedidoCliente())
                .periodoInicial(formatDate(source.getPeriodoInicial(), FORMAT_DATE_DEFAULT))
                .periodoFinal(formatDate(source.getPeriodoFinal(), FORMAT_DATE_DEFAULT))
                .numeroContrato(source.getNumeroContrato())
                .itens(itensDto)
                .build();
    }

    public String formatDate(LocalDate date, String outputPattern) {
        if (date == null) return null;

        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern(outputPattern);

        return date.format(dateFormatter);
    }
}
