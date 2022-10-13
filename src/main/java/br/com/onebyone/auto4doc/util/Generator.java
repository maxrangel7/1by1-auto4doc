package br.com.onebyone.auto4doc.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Generator {

    public static String getProtocolNumber() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"));
    }

}
