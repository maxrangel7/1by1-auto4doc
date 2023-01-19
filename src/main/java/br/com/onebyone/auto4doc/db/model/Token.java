package br.com.onebyone.auto4doc.db.model;

import lombok.Data;

@Data
public class Token {
    private final String tokenValue;
    private final String tipo;

    public Token(String tokenValue, String tipo) {
        this.tokenValue = tokenValue;
        this.tipo = tipo;
    }
}
