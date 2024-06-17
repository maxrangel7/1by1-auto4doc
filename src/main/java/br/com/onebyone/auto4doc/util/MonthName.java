package br.com.onebyone.auto4doc.util;

public enum MonthName {
    JAN("Janeiro"),
    FEV("Feveiro"),
    MAR("Março"),
    ABR("Abril"),
    MAI("Maio"),
    JUN("Junho"),
    JUL("Julho"),
    AGO("Agosto"),
    SET("Setembro"),
    OUT("Outubro"),
    NOV("Novembro"),
    DEZ("Dezembro")
    ;

    private final String name;

    MonthName(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }
}
