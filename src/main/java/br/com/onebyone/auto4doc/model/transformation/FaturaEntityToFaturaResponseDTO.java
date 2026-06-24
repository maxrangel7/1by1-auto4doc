package br.com.onebyone.auto4doc.model.transformation;

import br.com.onebyone.auto4doc.db.entity.FaturaEntity;
import br.com.onebyone.auto4doc.model.FaturaResponseDTO;

public class FaturaEntityToFaturaResponseDTO implements ModelTransformer<FaturaEntity, FaturaResponseDTO> {
    public static final String ERR_MSG_SRC_REQUIRED =
            "Source is required. Please call method 'from(SourceModel)' before calling transform().";

    @Override
    public FaturaResponseDTO transform(FaturaEntity source) {
        if (source == null) {
            throw new NullPointerException(ERR_MSG_SRC_REQUIRED);
        }
        return FaturaResponseDTO.builder()
                .id(source.getId())
                .uploadId(source.getUpload() != null ? source.getUpload().getId() : null)
                .fornecedor(source.getFornecedor())
                .cliente(source.getEstabelecimento())
                .numeroFatura(source.getNumeroFatura())
                .dataEmissao(source.getDataEmissao())
                .dataVencimento(source.getDataVencimento())
                .valorTotal(source.getValorTotal())
                .valorBruto(source.getValorBruto())
                .desconto(source.getDesconto())
                .status(source.getStatus() != null ? source.getStatus().name() : null)
                .caminhoPDF(source.getCaminhoPDF())
                .protocoloRecepcao(source.getProtocoloRecepcao())
                .codigoMensagem(source.getMensagem() != null ? source.getMensagem().getCodigo() : null)
                .descricaoMensagem(source.getMensagem() != null ? source.getMensagem().getDescricao() : null)
                .build();
    }
}
