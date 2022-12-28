package br.com.onebyone.auto4doc.service;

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
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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
        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentType("application/pdf");
        metadata.setContentLength(fileToUpload.getSize());

        amazonS3.putObject(bucketName, filename, fileToUpload.getInputStream(), metadata);
        log.info(String.format("File %s uploaded", fileToUpload.getName()));
    }

    public void copyFileToBucket(String sourceBucketName, String destinationBucketName, String filename) {
        log.info(String.format("Copiando %s para %s - %s", sourceBucketName, destinationBucketName, filename));
        CopyObjectResult result = amazonS3.copyObject(sourceBucketName, filename, destinationBucketName, filename);
        log.info(result.toString());
    }

    public File download(List<String> filesToDownload, String bucketName) {
        if (filesToDownload.size() == 1) {
            String filename = filesToDownload.get(0);
            File file = new File(filename);
            try (FileOutputStream fout = new FileOutputStream(file)) {
                S3Object s3Object = amazonS3.getObject(bucketName, filename);
                S3ObjectInputStream inputStream = s3Object.getObjectContent();
                byte[] content = IOUtils.toByteArray(inputStream);
                fout.write(content);
                fout.close();
                return file;
            } catch (AmazonS3Exception | IOException e) {
                log.error(e.getMessage());
            }
        } else if (filesToDownload.size() > 1) {
            String filename = null;
            File file = new File(String.format("Auto4Doc-%s.zip", dateFormat.format(new Date())));
            try (FileOutputStream destino = new FileOutputStream(file);
                 ZipOutputStream saida = new ZipOutputStream(new BufferedOutputStream(destino)))
            {
                // Remove duplicate files
                Set<String> names = new HashSet<>(filesToDownload);

                //Add the file to the ZIP

                for (String name : names) {
                    filename = name;
                    add(name, saida, bucketName);
                }

                return file;
            } catch (AmazonS3Exception | IOException e) {
                log.error(e + " - filename = " + filename);
            }
        }
        return null;
    }

    public void add(String filename, ZipOutputStream output, String bucketName) {
        int cont;
        byte[] data = new byte[TAMANHO_BUFFER];

        File file = new File(filename);
        S3Object s3Object = amazonS3.getObject(bucketName, filename);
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
            Files.delete(file.toPath());
        } catch (IOException e) {
            log.error(e + " - filename = " + filename);
        }
    }

    public void remove(String bucketName, String filename) {
        log.info("Deleting: " + bucketName + "/" + filename + ".pdf");
        amazonS3.deleteObject(new DeleteObjectRequest(bucketName, filename + ".pdf"));
    }
}
