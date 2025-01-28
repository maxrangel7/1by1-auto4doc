package br.com.onebyone.auto4doc.model.transformation;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.UsuarioEntity;
import br.com.onebyone.auto4doc.model.PermissaoEnum;
import br.com.onebyone.auto4doc.model.UsuarioReportDTO;

public class UsuarioEntityToUsuarioReportDTO implements ModelTransformer<UsuarioEntity, UsuarioReportDTO>{
    public static final String ERR_MSG_SRC_REQUIRED =
            "Source is required. Please call method 'from(SourceModel)' before calling transform().";

    @Override
    public UsuarioReportDTO transform(UsuarioEntity source) {
        if (source == null) {
            throw new NullPointerException(ERR_MSG_SRC_REQUIRED);
        }

        var estabelecimentos = new StringBuilder();
        for (EstabelecimentoEntity estabelecimentoEntity : source.getEstabelecimentos()) {
            estabelecimentos.append(estabelecimentoEntity.getEmpresaId());
            estabelecimentos.append("/");
            estabelecimentos.append(estabelecimentoEntity.getId());
            estabelecimentos.append("; ");
        }

        return UsuarioReportDTO
                .builder()
                .id(source.getId())
                .nome(source.getNome())
                .email(source.getEmail())
                .perfil(PermissaoEnum.forLabel(String.valueOf(source.getPerfil())).name())
                .notifica(source.isNotifica() ? "Sim" : "Não")
                .ativo(source.isAtivo() ? "Sim" : "Não")
                .deletado(source.isDeletado() ? "Sim" : "Não")
                .estabelecimentos(estabelecimentos.substring(0,estabelecimentos.toString().length()-2))
                .createdBy(source.getCreatedBy())
                .createdDate(source.getCreatedDate())
                .modifiedBy(source.getModifiedBy())
                .modifiedDate(source.getModifiedDate())
                .build();
    }
}
