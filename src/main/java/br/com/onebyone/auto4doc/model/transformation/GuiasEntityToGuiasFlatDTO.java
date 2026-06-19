package br.com.onebyone.auto4doc.model.transformation;

import br.com.onebyone.auto4doc.db.entity.GuiasEntity;
import br.com.onebyone.auto4doc.model.GuiasFlatDTO;
import br.com.onebyone.auto4doc.model.MensagemDTO;

public class GuiasEntityToGuiasFlatDTO implements ModelTransformer<GuiasEntity, GuiasFlatDTO>{
    public static final String ERR_MSG_SRC_REQUIRED =
            "Source is required. Please call method 'from(SourceModel)' before calling transform().";

    @Override
    public GuiasFlatDTO transform(GuiasEntity source) {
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

        return GuiasFlatDTO
                .builder()
                .id(source.getId())
                .estabelecimento(source.getEstabelecimento())
                .arrecadador(source.getArrecadador())
                .numeroGuia(source.getNumeroGuia())
                .cadastro(source.getCadastro())
                .dataDocumento(source.getDataDocumento())
                .dataVencimento(source.getDataVencimento())
                .impostoInfo(source.getImpostoInfo())
                .valorDocumento(source.getValorDocumento())
                .valorReceita(source.getValorReceita())
                .valorAcrescimo(source.getValorAcrescimo())
                .valorJuros(source.getValorJuros())
                .valorMulta(source.getValorMulta())
                .codigoNumerico(source.getCodigoNumerico())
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
