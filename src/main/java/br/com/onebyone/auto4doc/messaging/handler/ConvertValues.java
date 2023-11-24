package br.com.onebyone.auto4doc.messaging.handler;

import lombok.extern.slf4j.Slf4j;

import java.text.Normalizer;

@Slf4j
public class ConvertValues {
    public static String normalizeString(String input) {
        return Normalizer.normalize(input, Normalizer.Form.NFKD).toLowerCase().replaceAll("[^\\p{ASCII}]", "");
    }

    public static double convertValueToDouble(String input) {
        if (input.startsWith("R$")) {
            input = input.replace("R$ ", "");
        }

        String stringValue = input.replaceAll(",", ".");
        try {
            return Double.parseDouble(stringValue);
            //return Double.parseDouble(input.replaceAll("[,.]", "").replaceAll("[^0-9]", "")) / 100;
        } catch (Exception e) {
            log.error(e.getMessage());
            return 0.00;
        }
    }
}
