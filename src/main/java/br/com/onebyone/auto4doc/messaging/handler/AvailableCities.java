package br.com.onebyone.auto4doc.messaging.handler;

import java.util.Arrays;

public enum AvailableCities {
    SAO_PAULO("São Paulo", new SaoPauloHandler()),
    CAMPINAS("Campinas", new CampinasHandler());

    final String name;
    final CityHandler cityHandler;

    AvailableCities(String name, CityHandler cityHandler) {
        this.name = name;
        this.cityHandler = cityHandler;
    }

    public String getName() {
        return name;
    }

    public static AvailableCities getCity(String name) {
        return Arrays
                .stream(AvailableCities.values())
                .filter(city -> ConvertValues.normalizeString(city.name).equals(name))
                .findFirst()
                .orElse(null);
    }

}
