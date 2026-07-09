package br.com.onebyone.auto4doc.model.transformation;

import br.com.onebyone.auto4doc.db.entity.NotaCobrancaEntity;
import br.com.onebyone.auto4doc.db.entity.NotaCobrancaItemEntity;
import br.com.onebyone.auto4doc.model.MensagemDTO;
import br.com.onebyone.auto4doc.model.NotaCobrancaItemDTO;
import br.com.onebyone.auto4doc.model.NotaCobrancaResponseDTO;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class NotaCobrancaEntityToNotaCobrancaResponseDTO implements ModelTransformer<NotaCobrancaEntity, NotaCobrancaResponseDTO> {
    public static final String ERR_MSG_SRC_REQUIRED =
            "Source is required. Please call method 'from(SourceModel)' before calling transform().";

    @Override
    public NotaCobrancaResponseDTO transform(NotaCobrancaEntity source) {
        return transform(source, Collections.emptyList());
    }

    public NotaCobrancaResponseDTO transform(NotaCobrancaEntity source, List<NotaCobrancaItemEntity> itens) {
        if (source == null) {
            throw new NullPointerException(ERR_MSG_SRC_REQUIRED);
        }

        MensagemDTO mensagemDTO = null;
        if (source.getMensagem() != null) {
            mensagemDTO = MensagemDTO
                    .builder()
                    .codigo(source.getMensagem().getCodigo())
                    .descricao(source.getMensagem().getDescricao())
                    .build();
        }

        List<NotaCobrancaItemDTO> itensDto = itens == null ? Collections.emptyList() : itens.stream()
                .map(item -> NotaCobrancaItemDTO.builder()
                        .id(item.getId())
                        .numeroItem(item.getNumeroItem())
                        .descricao(item.getDescricao())
                        .quantidade(item.getQuantidade())
                        .valorUnitario(item.getValorUnitario())
                        .valorTotal(item.getValorTotal())
                        .build())
                .collect(Collectors.toList());

        return NotaCobrancaResponseDTO.builder()
                .id(source.getId())
                .fornecedor(source.getFornecedor())
                .estabelecimento(source.getEstabelecimento())
                .numeroNota(source.getNumeroNota())
                .dataEmissao(source.getDataEmissao())
                .dataVencimento(source.getDataVencimento())
                .valorTotal(source.getValorTotal())
                .status(source.getStatus() != null ? source.getStatus().name() : null)
                .protocoloRecepcao(source.getProtocoloRecepcao())
                .mensagemCodigo(source.getMensagem() != null ? source.getMensagem().getCodigo() : null)
                .mensagemDescricao(source.getMensagem() != null ? source.getMensagem().getDescricao() : null)
                .pedidoCliente(source.getPedidoCliente())
                .periodoInicial(source.getPeriodoInicial())
                .periodoFinal(source.getPeriodoFinal())
                .numeroContrato(source.getNumeroContrato())
                .indBaixado(source.getIndBaixado())
                .indIntegrado(source.getIndIntegrado())
                .modificar("N")
                .itens(itensDto)
                .build();
    }
}
