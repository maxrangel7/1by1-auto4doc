package br.com.onebyone.auto4doc.model.transformation;

import br.com.onebyone.auto4doc.db.entity.NotaDebitoEntity;
import br.com.onebyone.auto4doc.model.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class NotaDebitoEntityToNotaDebitoDTO implements ModelTransformer<NotaDebitoEntity, NotaDebitoDTO>{
    public static final String ERR_MSG_SRC_REQUIRED =
            "Source is required. Please call method 'from(SourceModel)' before calling transform().";

    public static final String FORMAT_DATE_DEFAULT = "yyyy-MM-dd";

    @Override
    public NotaDebitoDTO transform(NotaDebitoEntity source) {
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

        return NotaDebitoDTO
                .builder()
                .id(source.getId())
                .estabelecimento(TomadorDTO
                        .builder()
                        .cpf_cnpj(source.getEstabelecimento())
//                        .nome(source.getUpload().getCliente().getNome())
                        .build())
                .fornecedor(FornecedorDTO
                        .builder()
                        .cpf_cnpj(source.getFornecedor())
//                        .nome(source.getUpload().getAgente().getNome())
                        .build())
                .numero(source.getNumero())
                .dhEmissao(formatDate(source.getDhEmissao(),FORMAT_DATE_DEFAULT))
                .dataVencimento(formatDate(source.getDataVencimento(),FORMAT_DATE_DEFAULT))
                .valorND(source.getValorND())
                .indAprovador(source.getIndAprovador())
                .indRequisitante(source.getIndRequisitante())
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
