package br.com.onebyone.auto4doc.messaging.handler;

import java.text.Normalizer;

public class ConvertValues {
    public static String normalizeString(String input) {
        return Normalizer.normalize(input, Normalizer.Form.NFKD).toLowerCase().replaceAll("[^\\p{ASCII}]", "");
    }

    public static double convertValueToDouble(String input) {
        if (input.startsWith("R$")) {
            input = input.replace("R$ ", "");
        }
        try {
            return Double.parseDouble(input.replaceAll("[,.]", "").replaceAll("[^0-9]", "")) / 100;
        } catch (Exception e) {
            System.out.println(e.getMessage());
            return 0.00;
        }
    }
}
