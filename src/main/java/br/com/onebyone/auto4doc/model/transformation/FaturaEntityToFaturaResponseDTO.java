package br.com.onebyone.auto4doc.model.transformation;

import br.com.onebyone.auto4doc.db.entity.FaturaEntity;
import br.com.onebyone.auto4doc.model.FaturaResponseDTO;
import br.com.onebyone.auto4doc.model.MensagemDTO;

public class FaturaEntityToFaturaResponseDTO implements ModelTransformer<FaturaEntity, FaturaResponseDTO> {
    public static final String ERR_MSG_SRC_REQUIRED =
            "Source is required. Please call method 'from(SourceModel)' before calling transform().";

    @Override
    public FaturaResponseDTO transform(FaturaEntity source) {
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

        return FaturaResponseDTO
                .builder()
                .id(source.getId())
                .fornecedor(source.getFornecedor())
                .estabelecimento(source.getEstabelecimento())
                .numeroFatura(source.getNumeroFatura())
                .dataEmissao(source.getDataEmissao())
                .dataVencimento(source.getDataVencimento())
                .valorTotal(source.getValorTotal())
                .valorBruto(source.getValorBruto())
                .desconto(source.getDesconto())
                .status(source.getStatus().getLabel())
                .protocoloRecepcao(source.getProtocoloRecepcao())
                .mensagemCodigo(source.getMensagem() != null ? source.getMensagem().getCodigo() : null)
                .mensagemDescricao(source.getMensagem() != null ? source.getMensagem().getDescricao() : null)
                .indBaixado(source.getIndBaixado())
                .indIntegrado(source.getIndIntegrado())
                .modificar("N")
                .build();
    }
}
