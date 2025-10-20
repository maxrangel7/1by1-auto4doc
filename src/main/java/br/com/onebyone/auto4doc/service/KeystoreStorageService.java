package br.com.onebyone.auto4doc.service;

import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.model.ObjectMetadata;
import com.amazonaws.services.s3.model.S3Object;
import com.amazonaws.services.s3.model.S3ObjectInputStream;
import com.amazonaws.util.IOUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.IOException;

@Slf4j
@Service
public class KeystoreStorageService {

    private final AmazonS3 amazonS3;

    public KeystoreStorageService(AmazonS3 amazonS3) {
        this.amazonS3 = amazonS3;
    }

    /**
     * Faz o upload do arquivo JKS para o bucket S3
     */
    public void uploadJksFile(byte[] jksContent, String bucketName, String fileName) throws IOException {
        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentLength(jksContent.length);
        metadata.setContentType("application/octet-stream"); // tipo binário genérico

        try (ByteArrayInputStream bais = new ByteArrayInputStream(jksContent)) {
            amazonS3.putObject(bucketName, fileName, bais, metadata);
            log.info("Arquivo JKS '{}' enviado para o bucket '{}'", fileName, bucketName);
        } catch (Exception e) {
            log.error("Erro ao fazer upload do arquivo JKS: {}", e.getMessage());
            throw e;
        }
    }

    /**
     * Faz o download do arquivo JKS do bucket S3 e retorna como byte[]
     */
    public byte[] downloadJksFile(String bucketName, String fileName) throws IOException {
        try {
            S3Object s3Object = amazonS3.getObject(bucketName, fileName);
            S3ObjectInputStream inputStream = s3Object.getObjectContent();
            byte[] bytes = IOUtils.toByteArray(inputStream);
            inputStream.close();
            log.info("Arquivo JKS '{}' baixado do bucket '{}'", fileName, bucketName);
            return bytes;
        } catch (Exception e) {
            log.error("Erro ao fazer download do arquivo JKS: {}", e.getMessage());
            throw e;
        }
    }
}

