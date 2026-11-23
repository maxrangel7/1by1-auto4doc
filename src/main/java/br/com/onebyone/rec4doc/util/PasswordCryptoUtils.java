package br.com.onebyone.rec4doc.util;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

@Component
public class PasswordCryptoUtils {

    private final byte[] secretKeyBytes;

    public PasswordCryptoUtils(
            @Value("${spring.crypto.secret-key:}") String configuredSecretKey) {

        if (configuredSecretKey == null || configuredSecretKey.isBlank()) {
            throw new IllegalStateException(
                    "Chave de criptografia não configurada."
            );
        }

        byte[] keyBytes = configuredSecretKey.getBytes(StandardCharsets.UTF_8);

        if (keyBytes.length != 16
                && keyBytes.length != 24
                && keyBytes.length != 32) {
            throw new IllegalStateException(
                    "Chave AES inválida. O tamanho deve ser 16, 24 ou 32 bytes."
            );
        }

        this.secretKeyBytes = keyBytes;
    }

    public String encryptPassword(String password) throws Exception {

        SecretKeySpec keySpec =
                new SecretKeySpec(secretKeyBytes, "AES");

        Cipher cipher =
                Cipher.getInstance("AES/CBC/PKCS5Padding");

        byte[] iv = new byte[16];
        new SecureRandom().nextBytes(iv);

        IvParameterSpec ivSpec = new IvParameterSpec(iv);

        cipher.init(Cipher.ENCRYPT_MODE, keySpec, ivSpec);

        byte[] encrypted =
                cipher.doFinal(password.getBytes(StandardCharsets.UTF_8));

        byte[] encryptedWithIv = new byte[iv.length + encrypted.length];

        System.arraycopy(iv, 0, encryptedWithIv, 0, iv.length);
        System.arraycopy(encrypted, 0, encryptedWithIv, iv.length, encrypted.length);

        return Base64.getEncoder().encodeToString(encryptedWithIv);
    }

    public String decryptPassword(String encryptedPassword) throws Exception {

        byte[] encryptedIvTextBytes =
                Base64.getDecoder().decode(encryptedPassword);

        if (encryptedIvTextBytes.length <= 16) {
            throw new IllegalArgumentException(
                    "Conteúdo criptografado inválido."
            );
        }

        byte[] iv = new byte[16];

        System.arraycopy(encryptedIvTextBytes, 0, iv, 0, 16);

        IvParameterSpec ivSpec = new IvParameterSpec(iv);

        int encryptedSize = encryptedIvTextBytes.length - 16;

        byte[] encryptedBytes = new byte[encryptedSize];

        System.arraycopy(
                encryptedIvTextBytes, 16,
                encryptedBytes, 0, encryptedSize
        );

        SecretKeySpec keySpec =
                new SecretKeySpec(secretKeyBytes, "AES");

        Cipher cipher =
                Cipher.getInstance("AES/CBC/PKCS5Padding");

        cipher.init(Cipher.DECRYPT_MODE, keySpec, ivSpec);

        byte[] decrypted = cipher.doFinal(encryptedBytes);

        return new String(decrypted, StandardCharsets.UTF_8);
    }

    public static String encodePassword(String password) {
        return Base64.getEncoder()
                .encodeToString(password.getBytes(StandardCharsets.UTF_8));
    }

    public static String decodePassword(String encodedPassword) {
        byte[] decodedBytes =
                Base64.getDecoder().decode(encodedPassword);

        return new String(decodedBytes, StandardCharsets.UTF_8);
    }
}
