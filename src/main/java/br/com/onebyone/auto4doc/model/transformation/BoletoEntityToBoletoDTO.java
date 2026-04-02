package br.com.onebyone.auto4doc.model.transformation;

import br.com.onebyone.auto4doc.db.entity.BoletoEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.model.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class BoletoEntityToBoletoDTO implements ModelTransformer<BoletoEntity, BoletoDTO>{
    public static final String ERR_MSG_SRC_REQUIRED =
            "Source is required. Please call method 'from(SourceModel)' before calling transform().";

    public static final String FORMAT_DATE_TIME_DEFAULT = "yyyy-MM-dd'T'HH:mm:ss";

    @Override
    public BoletoDTO transform(BoletoEntity source) {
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

        return BoletoDTO
                .builder()
                .id(source.getId())
                .pagador(PagadorDTO
                        .builder()
                        .cpf_cnpj(source.getEstabelecimento())
                        //.nome(source.getUpload().getTomador().getNome())
                        .build())
                .beneficiario(BeneficiarioDTO
                        .builder()
                        .cpf_cnpj(source.getBeneficiario())
                        //.nome(source.getUpload().getPrestador().getNome())
                        .build())
                .numeroDocumento(source.getNumeroDocumento())
                .nossoNumero(source.getNossoNumero())
                .especieDocumento(source.getEspecieDocumento())
                .especieMoeda(source.getEspecieMoeda())
                .dataDocumento(formatDate(source.getDataDocumento(),FORMAT_DATE_TIME_DEFAULT))
                .dataVencimento(formatDate(source.getDataVencimento(),FORMAT_DATE_TIME_DEFAULT))
                .dataProcessamento(formatDate(source.getDataProcessamento(),FORMAT_DATE_TIME_DEFAULT))
                .valorDocumento(source.getValorDocumento())
                .valorDeducao(source.getValorDeducao())
                .valorCobrado(source.getValorCobrado())
                .valorAcrescimo(source.getValorAcrescimo())
                .valorDesconto(source.getValorDesconto())
                .valorMulta(source.getValorMulta())
                .codigoBarras(source.getCodigoBarras())
                .aceite(source.getAceite())
                .carteira(source.getCarteira())
                .caminhoPDF(source.getCaminhoPDF())
                .status(source.getStatus().getLabel())
                .mensagem(mensagemDTO)
                .build();
    }

    public String formatDate (LocalDate date, String outputPattern) {
        if (date == null) return null;

        // Create DateTimeFormatter instance with specified format
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern(outputPattern);

        return date.format(dateFormatter);
    }
}
