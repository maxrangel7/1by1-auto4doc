package br.com.onebyone.auto4doc.model.transformation;

import br.com.onebyone.auto4doc.db.entity.UploadEntity;
import br.com.onebyone.auto4doc.model.UploadDTO;

public class UploadEntityToUploadDTO implements ModelTransformer<UploadEntity, UploadDTO>{
    public static final String ERR_MSG_SRC_REQUIRED =
            "Source is required. Please call method 'from(SourceModel)' before calling transform().";

    @Override
    public UploadDTO transform(UploadEntity source) {
        if (source == null) {
            throw new NullPointerException(ERR_MSG_SRC_REQUIRED);
        }
        return UploadDTO
                .builder()
                .id(source.getId())
                .nomeArquivo(source.getNomeArquivo())
                .dataEnvio(source.getDataEnvio())
                .situacao(source.getSituacao().getLabel())
                .cnpjPrestador(source.getPrestador() != null ? source.getPrestador().getId() : null)
                .nomePrestador(source.getPrestador() != null ? source.getPrestador().getNome() : null)
                .cnpjTomador(source.getTomador() != null ? source.getTomador().getId() : null)
                .nomeTomador(source.getTomador() != null ? source.getTomador().getNome() : null)
                .numeroNota(source.getNumeroNota())
                .serieNota(source.getSerieNota())
                .dataEmissao(source.getDataEmissao())
                .observacao(source.getObservacao())
                .codigoMensagem(source.getMensagem() != null? source.getMensagem().getCodigo(): null)
                .descricaoMensagem(source.getMensagem() != null? source.getMensagem().getDescricao(): null)
                .protocolo(source.getProtocolo())
                .dhPrevisaoPagamento(source.getDhPrevisaoPagamento())
                .ordemServico(source.getOrdemServico())
                .indEditar(source.getIndEditar())
                .indExcluir(source.getIndExcluir())
                .build();
    }
}
