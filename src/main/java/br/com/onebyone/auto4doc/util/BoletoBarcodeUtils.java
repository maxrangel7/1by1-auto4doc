package br.com.onebyone.auto4doc.util;

public final class BoletoBarcodeUtils {

    private static final int LINHA_DIGITAVEL_LENGTH = 47;
    private static final int BARCODE_LENGTH = 44;

    private BoletoBarcodeUtils() {
    }

    public static String normalizeDigits(String value) {
        if (value == null) {
            return "";
        }
        return value.replaceAll("[^0-9]", "");
    }

    public static String toBarcode44(String value) {
        String digits = normalizeDigits(value);
        if (digits.length() == BARCODE_LENGTH) {
            return digits;
        }
        if (digits.length() == LINHA_DIGITAVEL_LENGTH) {
            return linhaDigitavelToBarcode(digits);
        }
        return digits;
    }

    public static String toLinhaDigitavel47(String value) {
        String digits = normalizeDigits(value);
        if (digits.length() == LINHA_DIGITAVEL_LENGTH) {
            return digits;
        }
        if (digits.length() == BARCODE_LENGTH) {
            return barcodeToLinhaDigitavel(digits);
        }
        return digits;
    }

    public static String preferLinhaDigitavelFormat(String value) {
        String digits = normalizeDigits(value);
        if (digits.isEmpty()) {
            return digits;
        }
        if (digits.length() == LINHA_DIGITAVEL_LENGTH) {
            return digits;
        }
        if (digits.length() == BARCODE_LENGTH) {
            return barcodeToLinhaDigitavel(digits);
        }
        return digits;
    }

    public static boolean areEquivalent(String textract, String pdf) {
        String textractBarcode = toBarcode44(textract);
        String pdfBarcode = toBarcode44(pdf);
        if (textractBarcode.isEmpty() || pdfBarcode.isEmpty()) {
            return textractBarcode.equals(pdfBarcode);
        }
        return textractBarcode.equals(pdfBarcode);
    }

    public static String reconcile(String textract, String pdf) {
        String pdfDigits = normalizeDigits(pdf);
        if (pdfDigits.isEmpty()) {
            return textract;
        }
        String pdfBarcode = toBarcode44(pdfDigits);
        if (areEquivalent(textract, pdfBarcode)) {
            return textract;
        }
        return preferLinhaDigitavelFormat(pdfBarcode.length() == BARCODE_LENGTH ? pdfBarcode : pdfDigits);
    }

    private static String linhaDigitavelToBarcode(String linha) {
        if (linha.length() != LINHA_DIGITAVEL_LENGTH) {
            return linha;
        }
        return linha.substring(0, 4)
                + linha.charAt(32)
                + linha.substring(33, 47)
                + linha.substring(4, 9)
                + linha.substring(10, 20)
                + linha.substring(21, 31);
    }

    private static String barcodeToLinhaDigitavel(String barcode) {
        if (barcode.length() != BARCODE_LENGTH) {
            return barcode;
        }

        String bancoMoeda = barcode.substring(0, 4);
        String dvGeral = barcode.substring(4, 5);
        String fator = barcode.substring(5, 9);
        String valor = barcode.substring(9, 19);
        String campoLivre = barcode.substring(19, 44);

        String campo1Base = bancoMoeda + campoLivre.substring(0, 5);
        String campo2Base = campoLivre.substring(5, 15);
        String campo3Base = campoLivre.substring(15, 25);

        String campo1 = campo1Base + mod10Febraban(campo1Base);
        String campo2 = campo2Base + mod10Febraban(campo2Base);
        String campo3 = campo3Base + mod10Febraban(campo3Base);
        String campo4 = dvGeral + fator + valor;

        return campo1 + campo2 + campo3 + campo4;
    }

    private static char mod10Febraban(String digits) {
        int multiplier = 2;
        int sum = 0;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int product = Character.getNumericValue(digits.charAt(i)) * multiplier;
            if (product > 9) {
                product = (product / 10) + (product % 10);
            }
            sum += product;
            multiplier = multiplier == 2 ? 1 : 2;
        }
        int remainder = sum % 10;
        int dv = remainder == 0 ? 0 : 10 - remainder;
        return (char) ('0' + dv);
    }
}
