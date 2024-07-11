package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.util.MonthName;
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
        int[] divider = {1, 10, 100 , 1000, 10000 , 100000, 1000000, 10000000, 100000000, 1000000000};

        // Remove blank spaces beginning string
        input = input.stripLeading();

        // Remove currency
        if (input.startsWith("R$") || input.startsWith("r$")) {
            input = input.replace("R$ ", "");
            input = input.replace("r$ ", "");
        }

        // If it has alphabetic characters, it returns zero
        if (input.matches(".*[a-zA-Z]+.*")) {
            return 0.00;
        }

        try {
            return Double.parseDouble(input.replaceAll("[^0-9]", "")) / divider[numberDecimalPlaces];
        } catch (Exception e) {
            log.error(e.getMessage());
            return 0.00;
        }
    }

    public static String convertShortMonthName(String date) {
        String[] splitDate = date.split("/");
        String monthName = MonthName.valueOf(splitDate[1]).getName();
        splitDate[1] = monthName;
        return String.format("%s/%s/%s", splitDate[0], splitDate[1], splitDate[2]);
    }
}
