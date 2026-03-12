package br.com.onebyone.auto4doc.model.transformation;

import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.model.MensagemDTO;
import br.com.onebyone.auto4doc.model.NFSeFlatDTO;

import java.util.Optional;

public class NFSeEntityToNFSeFlatDTO implements ModelTransformer<NFSeEntity, NFSeFlatDTO>{
    public static final String ERR_MSG_SRC_REQUIRED =
            "Source is required. Please call method 'from(SourceModel)' before calling transform().";

    @Override
    public NFSeFlatDTO transform(NFSeEntity source) {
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

        return NFSeFlatDTO
                .builder()
                .id(source.getId())
                .estabelecimento(source.getEstabelecimento())
                .prestador(source.getPrestador())
                .numeroNota(source.getNumeroNota())
                .serie(source.getSerie())
                .dhEmissao(source.getDhEmissao())
                .dhRecepcao(source.getDhRecepcao())
                .dhPrevisaoPagamento(source.getDhPrevisaoPagamento())
                .descricao(source.getDescricao())
                .formaPagamento(source.getFormaPagamento())
                .cancelada(source.getCancelada())
                .issRetido(source.getIssRetido())
                .servico(source.getServico())
                .servicoLC116(source.getServicoLC116())
                .valorServico(source.getValorServico())
                .valorDeducao(source.getValorDeducao())
                .valorNota(source.getValorNota())
                .aliqIss(source.getAliqIss())
                .valorIss(source.getValorIss())
                .valorPis(source.getValorPis())
                .valorCofins(source.getValorCofins())
                .valorCsll(source.getValorCsll())
                .valorIrrf(source.getValorIrrf())
                .valorInss(source.getValorInss())
                .valorCbs(source.getValorCbs())
                .valorIbs(source.getValorIbs())
                .valorPcc(source.getValorPcc())
                .rpsSerie(source.getRpsSerie())
                .rpsNumero(source.getRpsNumero())
                .codigoVerificacao(source.getCodigoVerificacao())
                .status(source.getStatus().getLabel())
                .observacao(source.getObservacao())
                .municipioCodigo(Optional.ofNullable(source.getMunicipio()).map(MunicipioEntity::getCodigo).orElse(null))
                .municipioNome(Optional.ofNullable(source.getMunicipio()).map(MunicipioEntity::getNome).orElse(null))
                .municipioUF(Optional.ofNullable(source.getMunicipio()).map(MunicipioEntity::getUf).orElse(null))
                .ordemServico(source.getOrdemServico())
                .ordemServicoLinha(source.getOrdemServicoLinha())
                .mensagemCodigo(mensagemDTO != null ? mensagemDTO.getCodigo() : null)
                .mensagemDescricao(mensagemDTO != null ?  mensagemDTO.getDescricao() : null)
                .indBaixado(source.getIndBaixado())
                .indIntegrado(source.getIndIntegrado())
                .protocoloRecepcao(source.getProtocoloRecepcao())
                .modificar("N")
                .build();
    }
}
