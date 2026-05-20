package br.com.onebyone.auto4doc.messaging.handler.guias;

import br.com.onebyone.auto4doc.messaging.handler.ConvertValues;
import lombok.Getter;

import java.util.Arrays;

@Getter
public enum AvailableEntities {
    CAMPO_LARGO("Campo Largo", "PR", new CampoLargoHandler()),
    PARANA("Paraná", "PR", new ParanaHandler());

    private final String name;
    private final String governo;
    private final EntityHandler entityHandler;

    AvailableEntities(String name, String governo, EntityHandler entityHandler) {
        this.name = name;
        this.governo = governo;
        this.entityHandler = entityHandler;
    }

    public static AvailableEntities getEntity(String name) {
        return Arrays
                .stream(AvailableEntities.values())
                .filter(entity -> ConvertValues.normalizeString(entity.name).equals(name))
                .findFirst()
                .orElse(null);
    }
}
