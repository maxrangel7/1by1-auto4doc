package br.com.onebyone.auto4doc.model.transformation;

import br.com.onebyone.auto4doc.db.entity.BoletoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.model.BoletoFlatDTO;
import br.com.onebyone.auto4doc.model.MensagemDTO;
import br.com.onebyone.auto4doc.model.NFSeFlatDTO;

import java.util.Optional;

public class BoletoEntityToBoletoFlatDTO implements ModelTransformer<BoletoEntity, BoletoFlatDTO>{
    public static final String ERR_MSG_SRC_REQUIRED =
            "Source is required. Please call method 'from(SourceModel)' before calling transform().";

    @Override
    public BoletoFlatDTO transform(BoletoEntity source) {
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

        return BoletoFlatDTO
                .builder()
                .id(source.getId())
                .estabelecimento(source.getEstabelecimento())
                .beneficiario(source.getBeneficiario())
                .nossoNumero(source.getNossoNumero())
                .numeroDocumento(source.getNumeroDocumento())
                .especieDocumento(source.getEspecieDocumento())
                .especieMoeda(source.getEspecieMoeda())
                .dataDocumento(source.getDataDocumento())
                .dataVencimento(source.getDataVencimento())
                .dataProcessamento(source.getDataProcessamento())
                .valorDocumento(source.getValorDocumento())
                .valorCobrado(source.getValorCobrado())
                .valorAcrescimo(source.getValorAcrescimo())
                .valorDeducao(source.getValorDeducao())
                .valorDesconto(source.getValorDesconto())
                .valorMulta(source.getValorMulta())
                .codigoBarras(source.getCodigoBarras())
                .aceite(source.getAceite())
                .carteira(source.getCarteira())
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
