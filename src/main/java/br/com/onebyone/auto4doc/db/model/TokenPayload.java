package br.com.onebyone.auto4doc.db.model;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TokenPayload {
    String permissoes;
    String sub;
    String exp;
    String iat;
}
