package br.com.onebyone.auto4doc.messaging.handlerBoletos;

import br.com.onebyone.auto4doc.messaging.handler.ConvertValues;
import lombok.Getter;

import java.util.Arrays;

@Getter
public enum AvailableBanks {
    BANCO_DO_BRASIL("Banco do Brasil", "001", new BancoDoBrasilHandler()),
    BANCO_BNDES("BNDES", "007", new BNDESHandler()),
    BANCO_BRADESCO("Bradesco", "237", new BradescoHandler()),
    BANCO_ITAU("Banco Itaú", "341", new ItauHandler());

    private final String name;
    private final String code;
    private final BankHandler bankHandler;

    AvailableBanks(String name, String code, BankHandler bankHandler) {
        this.name = name;
        this.code = code;
        this.bankHandler = bankHandler;
    }

    public static AvailableBanks getBank(String code) {
        return Arrays
                .stream(AvailableBanks.values())
                .filter(bank -> bank.code.equals(code))
                .findFirst()
                .orElse(null);
    }
}
