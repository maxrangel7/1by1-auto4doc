package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.model.*;
import com.amazonaws.util.IOUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Base64;
import java.util.Date;
import java.util.List;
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
        Base64.Encoder enc = Base64.getEncoder();
        byte[] encbytes = enc.encode(fileToUpload.getBytes());
        Base64.Decoder dec = Base64.getDecoder();
        byte[] barray2 = dec.decode(encbytes);
        InputStream fis = new ByteArrayInputStream(barray2);

        PutObjectResult response = amazonS3.putObject(bucketName,
                filename, fis, new ObjectMetadata());
        log.info(response.getETag());
    }

    public File download(List<NFSeEntity> filesToDownload, String bucketName) {
        if (filesToDownload.size() == 1) {
            String filename = filesToDownload.get(0).getArquivoPDF();
            File file = new File(filename);
            try {
                S3Object s3Object = amazonS3.getObject(bucketName, filename);
                S3ObjectInputStream inputStream = s3Object.getObjectContent();
                byte[] content = IOUtils.toByteArray(inputStream);
                FileOutputStream fout = new FileOutputStream(file);
                fout.write(content);
                fout.close();
                return file;
            } catch (AmazonS3Exception | IOException e) {
                log.error(e.getMessage());
            }
        } else {
            FileOutputStream destino;
            ZipOutputStream saida;
            File file = new File(String.format("Auto4Doc-%s.zip", dateFormat.format(new Date())));
            try {
                destino = new FileOutputStream(file);
                saida = new ZipOutputStream(new BufferedOutputStream(destino));

                for (NFSeEntity arq : filesToDownload) {
                    add(arq.getArquivoPDF(), saida, bucketName);
                }

                saida.close();
                return file;

            } catch (AmazonS3Exception | IOException e) {
                log.error(e.getMessage());
            }
        }
        return null;
    }

    public void add(String filename, ZipOutputStream output, String bucketName) throws IOException {
        int cont;
        byte[] data = new byte[TAMANHO_BUFFER];

        File file = new File(filename);
        S3Object s3Object = amazonS3.getObject(bucketName, filename);
        S3ObjectInputStream inputStream = s3Object.getObjectContent();
        byte[] content = IOUtils.toByteArray(inputStream);
        FileOutputStream fout = new FileOutputStream(file);
        fout.write(content);
        fout.close();

        BufferedInputStream source = new BufferedInputStream(new FileInputStream(file), TAMANHO_BUFFER);
        ZipEntry entry = new ZipEntry(file.getName());
        output.putNextEntry(entry);

        while ((cont = source.read(data, 0, TAMANHO_BUFFER)) != -1) {
            output.write(data, 0, cont);
        }

        source.close();

        file.delete();
    }
}
