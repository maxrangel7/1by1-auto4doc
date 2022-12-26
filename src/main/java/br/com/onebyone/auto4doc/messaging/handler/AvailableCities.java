package br.com.onebyone.auto4doc.messaging.handler;

import java.util.Arrays;

public enum AvailableCities {
    SAO_PAULO("São Paulo", "3550308", new SaoPauloHandler()),
    CAMPINAS("Campinas","3509502", new CampinasHandler()),
    CAMPO_GRANDE("Campo Grande","5002704", new City5002704Handler());

    private final String name;

    private final String cityCode;
    private final CityHandler cityHandler;

    AvailableCities(String name, String cityCode, CityHandler cityHandler) {
        this.name = name;
        this.cityCode = cityCode;
        this.cityHandler = cityHandler;
    }

    public String getName() {
        return name;
    }

    public String getCityCode() {
        return cityCode;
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
