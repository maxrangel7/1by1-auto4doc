package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.config.AwsS3Config;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.UploadEntity;
import br.com.onebyone.auto4doc.db.model.UploadStatus;
import br.com.onebyone.auto4doc.db.repository.dynamodb.UploadRepository;
import lombok.extern.slf4j.Slf4j;
import org.joda.time.DateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service
public class UploadService {

    private final UploadRepository uploadRepository;
    private final DocumentService documentService;

    private final AwsS3Config awsS3Config;

    public UploadService(UploadRepository uploadRepository,
                         DocumentService documentService, AwsS3Config awsS3Config) {
        this.uploadRepository = uploadRepository;
        this.documentService = documentService;
        this.awsS3Config = awsS3Config;
    }

    public UploadEntity saveUploadData(UploadEntity upload) {
        return this.uploadRepository.save(upload);
    }

    public Optional<UploadEntity> findById(String processId) {
        return this.uploadRepository.findById(processId);
    }

    public Page<UploadEntity> findByUsuario(String usuario, Pageable pageable) {
        return this.uploadRepository.findByUsuario(usuario, pageable);
    }

    public boolean sendNFSeToS3(String user, MultipartFile[] filesToUpload) {
        log.info("Sending files to S3");
        for (MultipartFile file : filesToUpload) {
            log.info(String.format("Sending file %s to S3 with %s bytes", file.getOriginalFilename(), file.getSize()));
            UploadEntity upload = createBaseUploadEntity(user, file);
            upload = saveUploadData(upload);
            String filenameToSend = upload.getId()
                    .concat(Objects.requireNonNull(file.getOriginalFilename())
                            .substring(file.getOriginalFilename().length() - 4)
                    );
            try {
                log.info(String.format("Sending file %s to S3 as %s", file.getOriginalFilename(), filenameToSend));
                String prestadorBucket = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.UPLOAD_BUCKET;
                this.documentService.sendFileToS3(file, filenameToSend, prestadorBucket);
            } catch (Exception e) {
                log.error(e.getMessage());
                upload.setSituacao(UploadStatus.REJECTED);
                return false;
            }
        }
        return true;
    }

    private UploadEntity createBaseUploadEntity(String user, MultipartFile file) {
        UploadEntity upload = new UploadEntity();
        upload.setUsuario(user);
        upload.setDataEnvio(new DateTime().toString());
        upload.setNomeArquivo(file.getOriginalFilename());
        upload.setSituacao(UploadStatus.PROCESSING);
        return upload;
    }

    public File getNFSeFile(String id) throws Exception {
        UploadEntity upload = this.uploadRepository.findById(id).orElseThrow(Exception::new);
        String filename = upload.getId() + ".pdf";
        String prestadorBucket = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.UPLOAD_BUCKET;
        return this.documentService.download(List.of(filename), prestadorBucket);
    }

    public void deleteUploadData(String id) throws Exception {
        UploadEntity upload = this.uploadRepository.findById(id).orElseThrow(Exception::new);
        if (!upload.getSituacao().equals(UploadStatus.REJECTED)) {
            throw new IllegalArgumentException("Somente upload com situação 'Rejeitado' pode ser excluído");
        }
        uploadRepository.delete(upload);
    }

    public void copyNFSeToTomador(NFSeEntity nfSeEntity) {
        String prestadorBucket = awsS3Config.getBaseBucketName().replace("//", "") + "/" + AwsS3Config.UPLOAD_BUCKET;
        String tomadorBucket = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.TOMADOR_BUCKET + "/" + nfSeEntity.getEstabelecimento();
        String key = nfSeEntity.getCaminhoPDF().replace(AwsS3Config.UPLOAD_BUCKET + "/", "");
        log.info(String.format("Copiando %s para o bucket %s", key, tomadorBucket));
        documentService.copyFileToBucket(prestadorBucket, tomadorBucket, key);
        log.info(String.format("Documento %s copiado para o bucket de tomador", nfSeEntity.getEstabelecimento()));
    }
}
