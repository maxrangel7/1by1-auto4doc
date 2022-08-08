package br.com.onebyone.auto4doc.db.model;

public class Token {

    private final String token;
    private final String tipo;

    public Token(String token, String tipo) {
        this.token = token;
        this.tipo = tipo;
    }

    public String getToken() {
        return token;
    }

    public String getTipo() {
        return tipo;
    }
}
