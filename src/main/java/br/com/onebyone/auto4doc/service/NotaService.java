package br.com.onebyone.auto4doc.service;

import com.amazonaws.services.s3.AmazonS3;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;

import java.util.Arrays;

@Service
public class NotaService {

    private final AmazonS3 amazonS3;

    @Value("${cloud.aws.s3.files-bucketname}")
    private String bucketname;

    private static final Logger LOGGER = LoggerFactory.getLogger(NotaService.class);

    public NotaService(AmazonS3 amazonS3) {
        this.amazonS3 = amazonS3;
    }

    public boolean salvaPdfnoS3(MultipartFile[] pdfNota, String recibo) throws IOException {

        System.out.println(pdfNota.length);
        Arrays.stream(pdfNota).forEach(e -> {
            System.out.println(e.getSize());
            System.out.println(e.getOriginalFilename());
            try{
                byte[] pdfByte = e.getBytes();
                File file = new File(e.getOriginalFilename());
                OutputStream out = new FileOutputStream(file);
                out.write(pdfByte);
                out.close();
                amazonS3.putObject(bucketname, e.getOriginalFilename(), file);
                file.delete();
            } catch (Exception ex){
                LOGGER.info(ex.getMessage());
            }
        });
        return true;
    }
}
