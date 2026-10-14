package br.com.onebyone.rec4doc.service;

import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.model.*;
import com.amazonaws.util.IOUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.file.Files;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Slf4j
@Service
public class DocumentService {
    static final int TAMANHO_BUFFER = 4096; // 4kb

    private final AmazonS3 amazonS3;
    private final DateFormat dateFormat = new SimpleDateFormat("yyyyMMddHHmmss");

    DocumentService(AmazonS3 amazonS3) {
        this.amazonS3 = amazonS3;
    }

    public void sendFileToS3(MultipartFile fileToUpload, String filename, String bucketName) throws IOException {
        sendFileToS3(fileToUpload, filename, bucketName, "application/pdf");
    }

    public void sendFileToS3(MultipartFile fileToUpload, String filename, String bucketName, String contentType) throws IOException {
        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentType(contentType != null ? contentType : "application/octet-stream");
        metadata.setContentLength(fileToUpload.getSize());

        amazonS3.putObject(bucketName, filename, fileToUpload.getInputStream(), metadata);
        log.info(String.format("File %s uploaded", fileToUpload.getName()));
    }

    /**
     * Retorna os bytes do arquivo no S3.
     * @param fullKey key no formato bucketName + "/" + key (ex: rec4doc-files-bucket/avatares/123/foto.png)
     */
    public byte[] getFileBytes(String fullKey) throws IOException {
        if (fullKey == null || !fullKey.contains("/")) {
            return new byte[0];
        }
        int firstSlash = fullKey.indexOf('/');
        String bucketName = fullKey.substring(0, firstSlash);
        S3Object s3Object = amazonS3.getObject(bucketName, fullKey);
        try (S3ObjectInputStream inputStream = s3Object.getObjectContent()) {
            return IOUtils.toByteArray(inputStream);
        }
    }

    /**
     * Baixa o conteúdo de um arquivo no S3 a partir de uma URI no formato s3://bucket/key.
     * Retorna null se a URI for inválida.
     */
    public String getXmlFromS3Uri(String s3Uri) throws IOException {
        if (s3Uri == null || !s3Uri.startsWith("s3://")) {
            return null;
        }
        String withoutScheme = s3Uri.substring("s3://".length());
        int firstSlash = withoutScheme.indexOf('/');
        if (firstSlash < 0) {
            return null;
        }
        String bucketName = withoutScheme.substring(0, firstSlash);
        String key = withoutScheme.substring(firstSlash + 1);
        S3Object s3Object = amazonS3.getObject(bucketName, key);
        try (S3ObjectInputStream inputStream = s3Object.getObjectContent()) {
            return new String(IOUtils.toByteArray(inputStream), java.nio.charset.StandardCharsets.UTF_8);
        }
    }

    public void copyFileToBucket(String sourceBucketName, String sourceFilename, String destinationBucketName, String destinationFilename) {
        log.info(String.format("Copiando %s/%s para %s/%s", sourceBucketName, sourceFilename, destinationBucketName, destinationFilename));
        CopyObjectResult result = amazonS3.copyObject(sourceBucketName, sourceFilename, destinationBucketName, destinationFilename);
        log.info(result.toString());
    }

    public File downloadPdfFile(String bucketname, String filename) {
        File file = new File(filename);
        try (FileOutputStream fout = new FileOutputStream(file)) {
            S3Object s3Object = amazonS3.getObject(bucketname, filename);
            S3ObjectInputStream inputStream = s3Object.getObjectContent();
            byte[] content = IOUtils.toByteArray(inputStream);
            fout.write(content);
        } catch (IOException e) {
            log.error(e.getMessage());
        }
        return file;
    }

    public File downloadZipFile(Map<String, List<String>> filesToDownload) {
        File file = new File(String.format("rec4doc-%s.zip", dateFormat.format(new Date())));
        try (FileOutputStream destino = new FileOutputStream(file);
             ZipOutputStream saida = new ZipOutputStream(new BufferedOutputStream(destino)))
        {
            // Iterate bucketname
            for (String bucketName : filesToDownload.keySet()) {
                List<String> filesName = filesToDownload.get(bucketName);

                // Iterate filename
                for (String name : filesName) {
                    add(name, saida, bucketName);
                }
            }
            saida.close();
            return file;
        } catch (IOException e) {
            log.error(e + " - filename = " + file.getAbsolutePath());
        }
        return file;
    }

    private void add(String filename, ZipOutputStream output, String bucketname) {
        int cont;
        byte[] data = new byte[TAMANHO_BUFFER];

        File file = new File(filename);
        S3Object s3Object = amazonS3.getObject(bucketname, filename);
        S3ObjectInputStream inputStream = s3Object.getObjectContent();
        byte[] content;
        try (FileOutputStream fout = new FileOutputStream(file);
             BufferedInputStream source = new BufferedInputStream(new FileInputStream(file), TAMANHO_BUFFER))
        {
            content = IOUtils.toByteArray(inputStream);
            fout.write(content);
            fout.close();

            ZipEntry entry = new ZipEntry(file.getName());
            output.putNextEntry(entry);

            while ((cont = source.read(data, 0, TAMANHO_BUFFER)) != -1) {
                output.write(data, 0, cont);
            }
        } catch (IOException e) {
            log.error(e.toString());
        }
        try {
            Files.delete(file.toPath());
        } catch (IOException e) {
            log.error(e.toString());
        }
    }

    public void remove(String bucketName, String filename) {
        log.info("Deleting: " + bucketName + "/" + filename + ".pdf");
        amazonS3.deleteObject(new DeleteObjectRequest(bucketName, filename + ".pdf"));
    }
}
