package br.com.onebyone.auto4doc.messaging.handler;

import lombok.extern.slf4j.Slf4j;

import java.text.Normalizer;

@Slf4j
public class ConvertValues {
    public static String normalizeString(String input) {
        return Normalizer.normalize(input, Normalizer.Form.NFKD).toLowerCase().replaceAll("[^\\p{ASCII}]", "");
    }

    public static double convertValueToDouble(String input) {
        try {
            return convertValueToDouble(input, 2);
        } catch (Exception e) {
            log.error(e.getMessage());
            return 0.00;
        }
    }

    public static double convertValueToDouble(String input, int numberDecimalPlaces) {
        int[] divider = {1, 10, 100 , 1000, 10000 , 100000};

        if (input.startsWith("R$")) {
            input = input.replace("R$ ", "");
        }

        try {
            return Double.parseDouble(input.replaceAll("[,.]", "").replaceAll("[^0-9]", "")) / divider[numberDecimalPlaces];
        } catch (Exception e) {
            log.error(e.getMessage());
            return 0.00;
        }
    }
}
