package br.com.onebyone.auto4doc.messaging.guias.handler;

import br.com.onebyone.auto4doc.messaging.model.ConvertValues;
import lombok.Getter;

import java.util.Arrays;

@Getter
public enum AvailableEntities {
    DAMSP("São Paulo", "Documento de Arrecadação", new DamspHandler()),
    DARE_SP("Estado de São Paulo", "Documento de Arrecadação", new DareSaoPauloHandler()),
    DARF("Receita Federal", "Documento de Arrecadação", new DarfHandler()),
    DIVIDA_CAMPO_LARGO("Campo Largo", "Divida Ativa", new DividaAtivaCampoLargoHandler()),
    DRAM_BH("Belo Horizonte", "Documento de Recolhimento", new DramHandler()),
    GNRE("Secretária de Estado da Fazenda", "GNRE", new GNREHandler()),
    GUIA_PARANA("Estado do Paraná", "Guia de Recolhimento", new GuiaRecolhimentoParanaHandler()),
    ISS_PIRACICABA("Piracicaba", "Arrecadação", new IssPiracicabaHandler()),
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
