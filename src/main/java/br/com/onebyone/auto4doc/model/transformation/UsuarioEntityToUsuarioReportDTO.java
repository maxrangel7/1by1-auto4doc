package br.com.onebyone.auto4doc.model.transformation;

import br.com.onebyone.auto4doc.db.entity.UsuarioEntity;
import br.com.onebyone.auto4doc.model.UsuarioReportDTO;

public class UsuarioEntityToUsuarioReportDTO implements ModelTransformer<UsuarioEntity, UsuarioReportDTO>{
    public static final String ERR_MSG_SRC_REQUIRED =
            "Source is required. Please call method 'from(SourceModel)' before calling transform().";

    @Override
    public UsuarioReportDTO transform(UsuarioEntity source) {
        if (source == null) {
            throw new NullPointerException(ERR_MSG_SRC_REQUIRED);
        }
        return UsuarioReportDTO
                .builder()
                .id(source.getId())
                .nome(source.getNome())
                .email(source.getEmail())
                .perfil(source.getPerfil())
                .notifica(source.isNotifica() ? "S" : "N")
                .ativo(source.isAtivo() ? "S" : "N")
                .deletado(source.isDeletado() ? "S" : "N")
                .createdBy(source.getCreatedBy())
                .createdDate(source.getCreatedDate())
                .modifiedBy(source.getModifiedBy())
                .modifiedDate(source.getModifiedDate())
                .build();
    }
}
