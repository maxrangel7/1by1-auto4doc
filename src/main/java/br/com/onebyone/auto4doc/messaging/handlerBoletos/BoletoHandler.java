package br.com.onebyone.auto4doc.messaging.handlerBoletos;

import br.com.onebyone.auto4doc.db.entity.*;
import br.com.onebyone.auto4doc.messaging.TextractHandlerException;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

@Component
public class BoletoHandler {
    private static final String BREAK_LINE = "\n";

    public static Boolean handleBoletoInformation(String content,
                                                   BoletoEntity boleto,
                                                   BeneficiarioEntity beneficiario,
                                                   EstabelecimentoEntity estabelecimento) throws TextractHandlerException {
        List<String> lines = Arrays.asList(content.split(BREAK_LINE));

        // 1. Extrair linha digitável (ou usar a já existente)
        String codigo = extractLinhaDigitavel(lines);

        if (codigo == null) {
            return false; // não é boleto
        }

        // limpa (garantia)
        codigo = codigo.replaceAll("[^0-9]", "");

        // salva no entity
        boleto.setCodigoBarras(codigo);

        // 2. Identificar banco
        String codigoBanco = codigo.substring(0, 3);
        boleto.setCodigoBarras(codigoBanco);

        AvailableBanks bank = AvailableBanks.getBank(codigoBanco);

        if (bank == null) {
            throw new TextractHandlerException("Banco não suportado: " + codigoBanco);
        }

        // 5. Delegar para handler específico do banco (se necessário)
        return bank.getBankHandler()
                .handle(lines, boleto, beneficiario, estabelecimento);
    }

    private static String extractLinhaDigitavel(List<String> lines) {
        for (String line : lines) {
            String normalized = line.replaceAll("[^0-9]", "");

            if (normalized.length() == 47 || normalized.length() == 48) {
                return normalized;
            }
        }
        return null;
    }
}
