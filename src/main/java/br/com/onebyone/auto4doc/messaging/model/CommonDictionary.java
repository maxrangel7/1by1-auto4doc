package br.com.onebyone.auto4doc.messaging.model;

import java.util.List;

public class CommonDictionary {
    public static final List<String> NFSE_LABEL = List.of(
            "nota fiscal eletronica de servicos",
            "nota fiscal eletronica de servico - nfs-e",
            "nota fiscal de servicos eletronica",
            "nota fiscal de servicos eletronica nfse",
            "documento auxiliar da nfs-e",
            "nota fiscal de servicos eletronica nfs-e");
    public static final List<String> TOWN_HALL_LABEL = List.of(
            "danfse v2.0",
            "danfse",
            "danfps-e",
            "danfpse",
            "prefeitura municipal da estancia turistica de",
            "prefeitura municipal da",
            "prefeitura municipal de",
            "prefeitura municipal do",
            "prefeitura municipal",
            "prefeitura da estancia turistica de",
            "prefeitura da estancia de",
            "prefeitura da cidade do",
            "prefeitura da cidade de",
            "prefeitura do municipio de",
            "prefeitura do",
            "prefeitura de",
            "municipio de",
            "municipio:",
            "municipio ",
            "pm de",
            "turistica de",
            "governo do",
            "prefeiturado");
    public static final List<String> GUIAS_LABEL = List.of(
            "guia de recolhimento do",
            "guia de recolhimento da",
            "guia de recolhimento de",
            "prefeitura municipal da estancia turistica de",
            "prefeitura municipal da",
            "prefeitura municipal de",
            "prefeitura municipal do",
            "prefeitura municipal",
            "prefeitura da estancia turistica de",
            "prefeitura da estancia de",
            "prefeitura da cidade do",
            "prefeitura da cidade de",
            "prefeitura do municipio de",
            "prefeitura do",
            "prefeitura de",
            "municipio de",
            "municipio ");

    public static final List<String> GUIAS_IMPOSTO_LABEL = List.of(
            "guia de recolhimento",
            "divida ativa",
            "issqn e taxas",
            "iptu",
            "icms",
            "fgts",
            "gnre",
            "documento de recolhimento",
            "documento de arrecadacao",
            "arrecadacao");
    public static final List<String> NOTA_DEBITO_LABEL = List.of(
            "voicercom",
            "dhl",
            "ceva");
    public static final List<String> FACTURAS_LABEL = List.of("ovniplast", "ampacet");
    public static final List<String> FATURA_FORNECEDOR_LABEL = List.of(
            "documento fornecedor",
            "fatura",
            "faturas");
    public static final String ORDEM_COMPRA = "ordem compra";
    public static final String ORDEM_COMPRA_LINHA = "linha";
}
