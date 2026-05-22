package br.com.onebyone.auto4doc.messaging.handler.guias;

import br.com.onebyone.auto4doc.messaging.handler.ConvertValues;
import lombok.Getter;

import java.util.Arrays;

@Getter
public enum AvailableEntities {
    DIVIDA_CAMPO_LARGO("Campo Largo", "Divida Ativa", new DividaAtivaCampoLargoHandler()),
    GUIA_PARANA("Estado do Paraná", "Guia de Recolhimento", new GuiaRecolhimentoParanaHandler()),
    ISSQN_CAMPO_LARGO("Campo Largo", "ISSQN e Taxas", new IssqnTaxasCampoLargoHandler());

    private final String orgao;
    private final String imposto;
    private final EntityHandler entityHandler;

    AvailableEntities(String orgao, String imposto, EntityHandler entityHandler) {
        this.orgao = orgao;
        this.imposto = imposto;
        this.entityHandler = entityHandler;
    }

    public static AvailableEntities getEntity(String orgao, String imposto) {
        return Arrays
                .stream(AvailableEntities.values())
                .filter(entity -> ConvertValues.normalizeString(entity.orgao).equals(orgao) && ConvertValues.normalizeString(entity.imposto).equals(imposto))
                .findFirst()
                .orElse(null);
    }
}
