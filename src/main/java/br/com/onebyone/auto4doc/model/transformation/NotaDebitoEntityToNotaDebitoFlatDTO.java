package br.com.onebyone.auto4doc.model.transformation;

import br.com.onebyone.auto4doc.db.entity.NotaDebitoEntity;
import br.com.onebyone.auto4doc.model.NotaDebitoFlatDTO;
import br.com.onebyone.auto4doc.model.MensagemDTO;

public class NotaDebitoEntityToNotaDebitoFlatDTO implements ModelTransformer<NotaDebitoEntity, NotaDebitoFlatDTO>{
    public static final String ERR_MSG_SRC_REQUIRED =
            "Source is required. Please call method 'from(SourceModel)' before calling transform().";

    @Override
    public NotaDebitoFlatDTO transform(NotaDebitoEntity source) {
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

        return NotaDebitoFlatDTO
                .builder()
                .id(source.getId())
                .estabelecimento(source.getEstabelecimento())
                .fornecedor(source.getFornecedor())
                .numero(source.getNumeroNota())
                .dataEmissao(source.getDhEmissao())
                .dataVencimento(source.getDataVencimento())
                .valorND(source.getValorND())
                .indIntegrado(source.getIndIntegrado())
                .indAprovador(source.getIndAprovador())
                .status(source.getStatus().getLabel())
                .mensagemCodigo(mensagemDTO != null ? mensagemDTO.getCodigo() : null)
                .mensagemDescricao(mensagemDTO != null ?  mensagemDTO.getDescricao() : null)
                .indBaixado(source.getIndBaixado())
                .indIntegrado(source.getIndIntegrado())
                .protocoloRecepcao(source.getProtocoloRecepcao())
                .modificar("N")
                .build();
    }
}
