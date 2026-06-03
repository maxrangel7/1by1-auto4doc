package br.com.onebyone.auto4doc.messaging.notaDebito.handler;

import br.com.onebyone.auto4doc.messaging.model.ConvertValues;
import lombok.Getter;

import java.util.Arrays;

@Getter
public enum AvailableSuppliers {
    CEVA("Ceva", new CevaHandler());
//    DHL("DHL", new DHLHandler()),
//    VOICERCOM("Voicercom", new VoicercomHandler());

    private final String supplier;
    private final SupplierHandler supplierHandler;

    AvailableSuppliers(String supplier, SupplierHandler supplierHandler) {
        this.supplier = supplier;
        this.supplierHandler = supplierHandler;
    }

    public static AvailableSuppliers getSupplier(String supplier) {
        return Arrays
                .stream(AvailableSuppliers.values())
                .filter(fornecedor -> ConvertValues.normalizeString(fornecedor.supplier).equals(supplier))
                .findFirst()
                .orElse(null);
    }
}
