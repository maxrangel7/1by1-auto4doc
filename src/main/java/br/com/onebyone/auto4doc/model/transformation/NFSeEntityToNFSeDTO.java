package br.com.onebyone.auto4doc.model.transformation;

import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.model.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class NFSeEntityToNFSeDTO implements ModelTransformer<NFSeEntity, NFSeDTO>{
    public static final String ERR_MSG_SRC_REQUIRED =
            "Source is required. Please call method 'from(SourceModel)' before calling transform().";

    public static final String FORMAT_DATE_TIME_DEFAULT = "yyyy-MM-dd'T'HH:mm:ss";

    @Override
    public NFSeDTO transform(NFSeEntity source) {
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

        TomadorDTO tomadorDTO;
        if (source.getUpload() != null && source.getUpload().getCliente() != null) {
            tomadorDTO = TomadorDTO
                    .builder()
                    .cpf_cnpj(source.getEstabelecimento())
                    .nome(source.getUpload().getCliente().getNome())
                    .build();
        } else {
            tomadorDTO = TomadorDTO
                    .builder()
                    .cpf_cnpj(source.getEstabelecimento())
                    .build();
        }

        PrestadorDTO prestadorDTO;
        if (source.getUpload() != null && source.getUpload().getAgente() != null) {
            prestadorDTO = PrestadorDTO
                    .builder()
                    .cpf_cnpj(source.getPrestador())
                    .nome(source.getUpload().getAgente().getNome())
                    .build();
        } else {
            prestadorDTO = PrestadorDTO
                    .builder()
                    .cpf_cnpj(source.getPrestador())
                    .build();
        }

        return NFSeDTO
                .builder()
                .id(source.getId())
                .tomador(tomadorDTO)
                .prestador(prestadorDTO)
                .numeroNota(source.getNumeroNota())
                .serie(source.getSerie())
                .dhEmissao(formatDateTime(source.getDhEmissao(),FORMAT_DATE_TIME_DEFAULT))
                .dhRecepcao(formatDateTime(source.getDhRecepcao(),FORMAT_DATE_TIME_DEFAULT))
                .dhPrevisaoPagamento(formatDateTime(source.getDhPrevisaoPagamento(),FORMAT_DATE_TIME_DEFAULT))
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
                .caminhoPDF(source.getCaminhoPDF())
                .status(source.getStatus().getLabel())
                .observacao(source.getObservacao())
                .municipio(resolveMunicipio(source))
                .ordemServico(source.getOrdemServico())
                .ordemServicoLinha(source.getOrdemServicoLinha())
                .mensagem(mensagemDTO)
                .indPossuiCce(source.getIndPossuiCce())
                .build();
    }

    public String formatDateTime (LocalDateTime date, String outputPattern) {
        if (date == null) return null;

        // Create DateTimeFormatter instance with specified format
        DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern(outputPattern);

        return date.format(dateTimeFormatter);
    }

    private MunicipioDTO resolveMunicipio(NFSeEntity source) {
        if (source.getMunicipio() == null) {
            return null;
        }

        return MunicipioDTO
                .builder()
                .codigo(source.getMunicipio().getCodigo())
                .nome(source.getMunicipio().getNome())
                .uf(source.getMunicipio().getUf())
                .build();
    }
}
