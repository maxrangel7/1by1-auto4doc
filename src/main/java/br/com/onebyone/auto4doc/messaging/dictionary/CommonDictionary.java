package br.com.onebyone.auto4doc.messaging.dictionary;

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
            "prefeitura municipal de",
            "prefeitura municipal do",
            "prefeitura municipal",
            "prefeitura do municipio de",
            "prefeitura da cidade do",
            "municipio de",
            "prefeitura do",
            "prefeitura de",
            "danfse",
            "prefeitura da estancia turistica de",
            "danfps-e",
            "prefeitura da estancia de",
            "prefeitura municipal da estancia turistica de",
            "pm de",
            "turistica de",
            "governo do");
    public static final List<String> FACTURAS_LABEL = List.of("ovniplast", "ampacet");
    public static final String ORDEM_COMPRA = "ordem compra";
    public static final String ORDEM_COMPRA_LINHA = "linha";
}
