package br.com.onebyone.auto4doc.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoletoBarcodeUtilsTest {

    private static final String LINHA_47 = "34191.09703 28140.694502 04331.660001 9 82070000055340";
    private static final String LINHA_47_DIGITS_OCR = "34191097032814069450204331660001982070000055340";
    private static final String LINHA_47_DIGITS_FROM_BARCODE = "34191097012814069450704331660003982070000055340";
    private static final String BARCODE_44 = "34199820700000553401097028140694500433166000";

    @Test
    void normalizeDigits_shouldRemoveNonNumericCharacters() {
        assertEquals("341910970328140694502043316600011",
                BoletoBarcodeUtils.normalizeDigits("34191.09703 28140.694502 04331.660001 1"));
    }

    @Test
    void toBarcode44_shouldKeep44DigitValue() {
        assertEquals(44, BoletoBarcodeUtils.toBarcode44(BARCODE_44).length());
        assertEquals(BARCODE_44, BoletoBarcodeUtils.toBarcode44(BARCODE_44));
    }

    @Test
    void toBarcode44_shouldConvert47DigitLinhaDigitavel() {
        String converted = BoletoBarcodeUtils.toBarcode44(LINHA_47);
        assertEquals(44, converted.length());
        assertEquals(BARCODE_44, converted);
    }

    @Test
    void toLinhaDigitavel47_shouldConvertBarcode44() {
        String converted = BoletoBarcodeUtils.toLinhaDigitavel47(BARCODE_44);
        assertEquals(47, converted.length());
        assertEquals(LINHA_47_DIGITS_FROM_BARCODE, converted);
    }

    @Test
    void toLinhaDigitavel47_shouldKeep47DigitValue() {
        assertEquals(LINHA_47_DIGITS_OCR, BoletoBarcodeUtils.toLinhaDigitavel47(LINHA_47));
    }

    @Test
    void toLinhaDigitavel47_roundTripWithToBarcode44() {
        String fromBarcode = BoletoBarcodeUtils.toLinhaDigitavel47(BARCODE_44);
        assertEquals(LINHA_47_DIGITS_FROM_BARCODE, fromBarcode);
        assertEquals(BARCODE_44, BoletoBarcodeUtils.toBarcode44(fromBarcode));
    }

    @Test
    void areEquivalent_shouldMatchBarcodeAndLinhaDigitavel() {
        String barcodeFromLinha = BoletoBarcodeUtils.toBarcode44(LINHA_47);
        assertTrue(BoletoBarcodeUtils.areEquivalent(LINHA_47, barcodeFromLinha));
    }

    @Test
    void areEquivalent_shouldDetectDifferentValues() {
        assertFalse(BoletoBarcodeUtils.areEquivalent("12345678901234567890123456789012345678901234",
                "99999999999999999999999999999999999999999999"));
    }

    @Test
    void reconcile_shouldReturnLinha47WhenPdfIsBarcode44() {
        String textract = "12345678901234567890123456789012345678901234";
        String expected = BoletoBarcodeUtils.toLinhaDigitavel47(BARCODE_44);
        assertEquals(expected, BoletoBarcodeUtils.reconcile(textract, BARCODE_44));
        assertEquals(47, BoletoBarcodeUtils.reconcile(textract, BARCODE_44).length());
    }

    @Test
    void reconcile_shouldPreferPdfWhenDivergent() {
        String textract = "12345678901234567890123456789012345678901234";
        String pdf = "99999999999999999999999999999999999999999999";
        String expected = BoletoBarcodeUtils.toLinhaDigitavel47(pdf);
        assertEquals(expected, BoletoBarcodeUtils.reconcile(textract, pdf));
        assertEquals(47, BoletoBarcodeUtils.reconcile(textract, pdf).length());
    }

    @Test
    void reconcile_shouldKeepTextractWhenEquivalent() {
        String barcodeFromLinha = BoletoBarcodeUtils.toBarcode44(LINHA_47);
        assertEquals(LINHA_47, BoletoBarcodeUtils.reconcile(LINHA_47, barcodeFromLinha));
    }

    @Test
    void reconcile_shouldKeepTextractLinha47WhenEquivalent() {
        assertEquals(LINHA_47_DIGITS_OCR, BoletoBarcodeUtils.reconcile(LINHA_47_DIGITS_OCR, BARCODE_44));
    }

    @Test
    void reconcile_shouldKeepTextractWhenPdfIsEmpty() {
        assertEquals("123", BoletoBarcodeUtils.reconcile("123", ""));
        assertEquals("123", BoletoBarcodeUtils.reconcile("123", null));
    }
}
