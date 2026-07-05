package br.com.onebyone.auto4doc.model.transformation;

import br.com.onebyone.auto4doc.db.entity.GuiasEntity;
import br.com.onebyone.auto4doc.model.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class GuiasEntityToGuiasDTO implements ModelTransformer<GuiasEntity, GuiasDTO>{
    public static final String ERR_MSG_SRC_REQUIRED =
            "Source is required. Please call method 'from(SourceModel)' before calling transform().";

    public static final String FORMAT_DATE_DEFAULT = "yyyy-MM-dd";

    @Override
    public GuiasDTO transform(GuiasEntity source) {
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

        return GuiasDTO
                .builder()
                .id(source.getId())
                .contribuinte(ContribuinteDTO
                        .builder()
                        .cpf_cnpj(source.getEstabelecimento())
//                        .nome(source.getUpload().getCliente().getNome())
                        .build())
                .arrecadador(ArrecadadorDTO
                        .builder()
                        .codigo(source.getArrecadador())
//                        .nome(source.getUpload().getAgente().getNome())
                        .build())
                .numeroGuia(source.getNumeroGuia())
                .cadastro(source.getCadastro())
                .dataDocumento(formatDate(source.getDataDocumento(),FORMAT_DATE_DEFAULT))
                .dataVencimento(formatDate(source.getDataVencimento(),FORMAT_DATE_DEFAULT))
                .impostoInfo(source.getImpostoInfo())
                .valorDocumento(source.getValorDocumento())
                .valorJuros(source.getValorJuros())
                .valorReceita(source.getValorReceita())
                .valorAcrescimo(source.getValorAcrescimo())
                .valorMulta(source.getValorMulta())
                .valorDeducoes(source.getValorDeducoes())
                .valorCobrado(source.getValorCobrado())
                .codigoNumerico(source.getCodigoNumerico())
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
