package br.com.onebyone.auto4doc.messaging.handler;

import java.util.Arrays;

public enum AvailableCities {
    LONDRINA("Londrina", "4113700", "41", new City4113700Handler()),
    ESTEIO("Esteio", "4307708", "43", new City4307708Handler()),
    SAO_PAULO("São Paulo", "3550308", "35", new SaoPauloHandler()),
    CAMPINAS("Campinas", "3509502", "35", new CampinasHandler()),
    DIADEMA("Diadema", "3513801", "35", new City3513801Handler()),
    SAO_BERNARDO_CAMPO("São Bernardo do Campo", "3548708", "35", new City3548708Handler()),
    CAMPO_GRANDE("Campo Grande", "5002704", "50", new City5002704Handler()),
    STA_RITA_SAPUCAI("Santa Rita do Sapucai", "3159605", "31", new City3159605Handler()),
    CONCEICAO_OUROS("Conceição dos Ouros", "3117801", "31", new City3117801Handler()),
    LAVRAS("Lavras", "3138203", "31", new City3138203Handler()),
    CABO_SANTO_AGOSTINHO("Cabo de Santo Agostinho", "2602902", "26", new City2602902Handler()),
    CACHOEIRA_MINAS("Cachoeira de Minas", "3109709", "31", new City3109709Handler()),
    MANAUS("Manaus", "1302603", "13", new City1302603Handler()),
    LORENA("Lorena", "3527207", "35", new City3527207Handler());

    private final String name;
    private final String cityCode;
    private final String uf;
    private final CityHandler cityHandler;

    AvailableCities(String name, String cityCode, String uf, CityHandler cityHandler) {
        this.name = name;
        this.cityCode = cityCode;
        this.uf = uf;
        this.cityHandler = cityHandler;
    }

    public String getName() {
        return name;
    }

    public String getCityCode() {
        return cityCode;
    }

    public String getUf() {
        return uf;
    }

    public CityHandler getCityHandler() {
        return cityHandler;
    }

    public static AvailableCities getCity(String name) {
        return Arrays
                .stream(AvailableCities.values())
                .filter(city -> ConvertValues.normalizeString(city.name).equals(name))
                .findFirst()
                .orElse(null);
    }

}
