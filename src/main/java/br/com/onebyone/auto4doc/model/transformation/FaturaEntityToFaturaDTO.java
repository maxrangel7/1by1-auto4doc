package br.com.onebyone.auto4doc.model.transformation;

import br.com.onebyone.auto4doc.db.entity.FaturaEntity;
import br.com.onebyone.auto4doc.model.FaturaDTO;
import br.com.onebyone.auto4doc.model.MensagemDTO;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class FaturaEntityToFaturaDTO implements ModelTransformer<FaturaEntity, FaturaDTO> {
    public static final String ERR_MSG_SRC_REQUIRED =
            "Source is required. Please call method 'from(SourceModel)' before calling transform().";

    public static final String FORMAT_DATE_DEFAULT = "yyyy-MM-dd";

    @Override
    public FaturaDTO transform(FaturaEntity source) {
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

        return FaturaDTO
                .builder()
                .id(source.getId())
                .fornecedor(source.getFornecedor())
                .cliente(source.getEstabelecimento())
                .numeroFatura(source.getNumeroFatura())
                .dataEmissao(formatDate(source.getDataEmissao(), FORMAT_DATE_DEFAULT))
                .dataVencimento(formatDate(source.getDataVencimento(), FORMAT_DATE_DEFAULT))
                .valorTotal(source.getValorTotal())
                .valorBruto(source.getValorBruto())
                .desconto(source.getDesconto())
                .caminhoPDF(source.getCaminhoPDF())
                .protocoloRecepcao(source.getProtocoloRecepcao())
                .status(source.getStatus() != null ? source.getStatus().getLabel() : null)
                .mensagem(mensagemDTO)
                .build();
    }

    public String formatDate(LocalDate date, String outputPattern) {
        if (date == null) return null;

        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern(outputPattern);

        return date.format(dateFormatter);
    }
}
