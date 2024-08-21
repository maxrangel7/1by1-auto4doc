package br.com.onebyone.auto4doc.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Generator {

    public static String getProtocolNumber() {
        //return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"));
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + getRandomNumber(100, 999);
    }

    public static String getProtocolNumber(LocalDateTime dateUpload) {
        return dateUpload.format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + getRandomNumber(100, 999);
    }

    public static int getRandomNumber(int min, int max) {
        return (int) ((Math.random() * (max - min)) + min);
    }
}
