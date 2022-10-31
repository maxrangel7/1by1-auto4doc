package br.com.onebyone.auto4doc.messaging.handler;

import java.util.Arrays;

public enum AvailableCities {
    SAO_PAULO("São Paulo", "0000000", new SaoPauloHandler()),
    CAMPINAS("Campinas","0000000", new CampinasHandler());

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
