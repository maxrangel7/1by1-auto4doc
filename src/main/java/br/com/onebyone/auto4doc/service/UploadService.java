package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.config.AwsS3Config;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.UploadEntity;
import br.com.onebyone.auto4doc.db.entity.UsuarioEntity;
import br.com.onebyone.auto4doc.db.model.UploadStatus;
import br.com.onebyone.auto4doc.db.repository.UploadFilter;
import br.com.onebyone.auto4doc.db.repository.UploadRepository;
import br.com.onebyone.auto4doc.util.ProtocolPdfGenerator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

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

    public Optional<UploadEntity> findById(UUID processId) {
        return this.uploadRepository.findById(processId);
    }

    public Page<UploadEntity> findByUsuario(String email, Pageable pageable) {
        return this.uploadRepository.findByUsuarioEmail(email, pageable);
    }

    public Page<UploadEntity> search(UploadFilter uploadFilter, Pageable pageable) {
        return uploadRepository.search(uploadFilter, pageable);
    }

    public boolean sendNFSeToS3(UsuarioEntity user, MultipartFile[] filesToUpload) {
        log.info("Sending files to S3");
        for (MultipartFile file : filesToUpload) {
            log.info(String.format("Sending file %s to S3 with %s bytes", file.getOriginalFilename(), file.getSize()));
            UploadEntity upload = createBaseUploadEntity(user, file);
            upload = saveUploadData(upload);
            String originalFilename = Objects.requireNonNull(file.getOriginalFilename());
            String filenameToSend = upload.getId().toString()
                    .concat(originalFilename.substring(originalFilename.length() - 4));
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

    private UploadEntity createBaseUploadEntity(UsuarioEntity user, MultipartFile file) {
        UploadEntity upload = new UploadEntity();
        upload.setUsuario(user);
        upload.setDataEnvio(LocalDateTime.now());
        upload.setNomeArquivo(file.getOriginalFilename());
        upload.setSituacao(UploadStatus.PROCESSING);
        return upload;
    }

    public ByteArrayOutputStream getProtocolPdf(String id) throws Exception {
        UploadEntity upload = uploadRepository.findById(UUID.fromString(id)).orElseThrow(Exception::new);

        String _prestador;
        if (upload.getPrestador() != null) _prestador = upload.getPrestador().getNome();
        else _prestador = "";

        String _tomador;
        if (upload.getTomador() != null) _tomador = upload.getTomador().getNome();
        else _tomador = "";

        String _serie;
        if (upload.getSerieNota() != null) _serie = upload.getSerieNota();
        else _serie = "";

        int lenNomePrestador = Math.min(_prestador.length(), 42);
        int lenNomeTomador = Math.min(_tomador.length(), 42);

        ProtocolPdfGenerator pdf =
                ProtocolPdfGenerator.builder()
                        .prestador(_prestador.substring(0,lenNomePrestador))
                        .numero(upload.getProtocolo())
                        .dhEmissao(upload.getDataEnvio())
                        .nfseNumero(upload.getNumeroNota())
                        .nfseSerie(_serie)
                        .nfseDhEmissao(upload.getDataEmissao())
                        .tomador(_tomador.substring(0,lenNomeTomador))
                        .build();

        return pdf.generatePdfInMemory();
    }

    public File getNFSeFile(String id) throws Exception {
        UploadEntity upload = this.uploadRepository.findById(UUID.fromString(id)).orElseThrow(Exception::new);
        String filename = upload.getId() + ".pdf";
        String bucketname = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.UPLOAD_BUCKET;

        return this.documentService.downloadPdfFile(bucketname, filename);
    }

    public void deleteUploadData(String id) throws Exception {
        UploadEntity upload = this.uploadRepository.findById(UUID.fromString(id)).orElseThrow(Exception::new);
        if (!upload.getSituacao().equals(UploadStatus.REJECTED)) {
            throw new IllegalArgumentException("Somente upload com situação 'Rejeitado' pode ser excluído");
        }
        String bucketName = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.UPLOAD_BUCKET;
        documentService.remove(bucketName, upload.getId().toString());
        uploadRepository.delete(upload);
    }

    public void copyNFSeToTomador(NFSeEntity nfSeEntity) {
        String prestadorBucket = awsS3Config.getBaseBucketName().replace("//", "") + "/" + AwsS3Config.UPLOAD_BUCKET;
        String prestadorFilename = nfSeEntity.getUpload().getId().toString().replace(AwsS3Config.UPLOAD_BUCKET + "/", "") + ".pdf";

        String tomadorBucket = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.TOMADOR_BUCKET + "/" + nfSeEntity.getEstabelecimento();
        String tomadorFilename = nfSeEntity.getCaminhoPDF().replace(AwsS3Config.UPLOAD_BUCKET + "/", "");

        documentService.copyFileToBucket(prestadorBucket, prestadorFilename, tomadorBucket, tomadorFilename);
        log.info(String.format("Documento %s copiado para o bucket de tomador", nfSeEntity.getNumeroNota()));
    }
}
