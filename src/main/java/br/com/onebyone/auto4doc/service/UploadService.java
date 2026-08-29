package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.config.AwsS3Config;
import br.com.onebyone.auto4doc.db.entity.*;
import br.com.onebyone.auto4doc.db.repository.NFSeRepository;
import br.com.onebyone.auto4doc.db.model.UploadStatus;
import br.com.onebyone.auto4doc.db.repository.UploadFilter;
import br.com.onebyone.auto4doc.db.repository.UploadRepository;
import br.com.onebyone.auto4doc.model.UploadDTO;
import br.com.onebyone.auto4doc.model.transformation.UploadEntityToUploadDTO;
import br.com.onebyone.auto4doc.util.ExcelFileCreator;
import br.com.onebyone.auto4doc.util.FileToMultipartFile;
import br.com.onebyone.auto4doc.util.ProtocolPdfGenerator;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class UploadService {
    private final DateFormat dateFormat = new SimpleDateFormat("yyyyMMddHHmmss");
    private final UploadRepository uploadRepository;
    private final DocumentService documentService;
    private final MensagemService mensagemService;
    private final AwsS3Config awsS3Config;

    public UploadService(UploadRepository uploadRepository,
                         DocumentService documentService, MensagemService mensagemService, AwsS3Config awsS3Config, NFSeRepository nfSeRepository) {
        this.uploadRepository = uploadRepository;
        this.documentService = documentService;
        this.mensagemService = mensagemService;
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
        Page<UploadEntity> uploads = uploadRepository.search(uploadFilter, pageable);

        if (uploads.isEmpty()) {
            return uploads;
        }

        List<String> ids = uploads.getContent()
                .stream()
                .map(upload -> upload.getId().toString())
                .collect(Collectors.toList());

        List<Object[]> tipos = uploadRepository.findTiposDocumentos(ids);

        Map<String, String> tiposPorUpload = tipos.stream()
                .filter(row -> row[1] != null)
                .collect(Collectors.toMap(
                        row -> String.valueOf(row[0]),
                        row -> (String) row[1]
                ));

        for (UploadEntity upload : uploads.getContent()) {
            upload.setTipoDoc(tiposPorUpload.get(upload.getId().toString()));
        }

        return uploads;
    }

    public List<UploadEntity> search(UploadFilter uploadFilter) {
        return uploadRepository.search(uploadFilter);
    }

    public List<UploadEntity> searchNotasParaAnalise(UploadFilter filter) {
        List<UploadEntity> allFiltered = uploadRepository.search(filter);

        return allFiltered.stream()
                .filter(upload -> {
                    UploadStatus status = upload.getSituacao();

                    if (status == UploadStatus.PROCESSING || status == UploadStatus.WAITING) {
                        return true;
                    }

                    if (status == UploadStatus.REJECTED && upload.getMensagem() != null) {
                        try {
                            int codigo = Integer.parseInt(upload.getMensagem().getCodigo());
                            return codigo >= 1 && codigo <= 5;
                        } catch (NumberFormatException e) {
                            return false;
                        }
                    }

                    return false;
                })
                .collect(Collectors.toList());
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
                this.documentService.sendFileToS3(file, filenameToSend.toLowerCase(), prestadorBucket);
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

        String prestador = (upload.getAgente() != null) ? upload.getAgente().getNome() : "";

        String tomador = (upload.getCliente() != null) ? upload.getCliente().getNome() : "";

        String serie = (upload.getSerieNota() != null) ? upload.getSerieNota() : "";

        int lenNomePrestador = Math.min(prestador.length(), 42);
        int lenNomeTomador = Math.min(tomador.length(), 42);

        LocalDateTime dhProtocolo =
                LocalDateTime.parse(upload.getProtocolo().substring(0, 14),DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));

        ProtocolPdfGenerator pdf =
                ProtocolPdfGenerator.builder()
                        .prestador(prestador.substring(0,lenNomePrestador))
                        .numero(upload.getProtocolo())
                        .dhEmissao(dhProtocolo)
                        .nfseNumero(upload.getNumeroNota())
                        .nfseSerie(serie)
                        .nfseDhEmissao(upload.getDataEmissao())
                        .tomador(tomador.substring(0,lenNomeTomador))
                        .build();

        return pdf.generatePdfInMemory();
    }

    public File getUploadPdfFile(UploadEntity upload) {
        String filename = upload.getId() + ".pdf";
        String bucketname = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.UPLOAD_BUCKET;
        return documentService.downloadPdfFile(bucketname, filename);
    }

    public File getNFSeFile(String id) throws Exception {
        UploadEntity upload = this.uploadRepository.findById(UUID.fromString(id)).orElseThrow(Exception::new);
        return getUploadPdfFile(upload);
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

        String tomadorBucket = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.NFSE_BUCKET + "/" + AwsS3Config.TOMADOR_BUCKET + "/" + nfSeEntity.getEstabelecimento();
        String tomadorFilename = nfSeEntity.getCaminhoPDF().replace(AwsS3Config.UPLOAD_BUCKET + "/", "");

        documentService.copyFileToBucket(prestadorBucket, prestadorFilename, tomadorBucket, tomadorFilename);
        log.info(String.format("Documento %s copiado para o bucket de tomador", nfSeEntity.getNumeroNota()));
    }

    public void copyBoletoToPagador(BoletoEntity boletoEntity) {
        String beneficiarioBucket = awsS3Config.getBaseBucketName().replace("//", "") + "/" + AwsS3Config.UPLOAD_BUCKET;
        String beneficiarioFilename = boletoEntity.getUpload().getId().toString().replace(AwsS3Config.UPLOAD_BUCKET + "/", "") + ".pdf";

        String pagadorBucket = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.BOLETO_BUCKET + "/" + AwsS3Config.PAGADOR_BUCKET + "/" + boletoEntity.getEstabelecimento();
        String pagadorFilename = boletoEntity.getCaminhoPDF().replace(AwsS3Config.UPLOAD_BUCKET + "/", "");

        documentService.copyFileToBucket(beneficiarioBucket, beneficiarioFilename, pagadorBucket, pagadorFilename);
        log.info(String.format("Documento %s copiado para o bucket do pagador", boletoEntity.getNumeroDocumento()));
    }

    public void copyGuiaToContribuinte(GuiasEntity guiasEntity) {
        String arrecadadorBucket = awsS3Config.getBaseBucketName().replace("//", "") + "/" + AwsS3Config.UPLOAD_BUCKET;
        String arrecadadorFilename = guiasEntity.getUpload().getId().toString().replace(AwsS3Config.UPLOAD_BUCKET + "/", "") + ".pdf";

        String contribuinteBucket = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.GUIAS_BUCKET + "/" + AwsS3Config.CONTRIBUINTE_BUCKET + "/" + guiasEntity.getEstabelecimento();
        String contribuinteFilename = guiasEntity.getCaminhoPDF().replace(AwsS3Config.UPLOAD_BUCKET + "/", "");

        documentService.copyFileToBucket(arrecadadorBucket, arrecadadorFilename, contribuinteBucket, contribuinteFilename);
        log.info(String.format("Documento %s copiado para o bucket do contribuinte", guiasEntity.getNumeroGuia()));
    }

    public void copyNotaDebitoToCliente(NotaDebitoEntity notaDebitoEntity) {
        String fornecedorBucket = awsS3Config.getBaseBucketName().replace("//", "") + "/" + AwsS3Config.UPLOAD_BUCKET;
        String fornecedorFilename = notaDebitoEntity.getUpload().getId().toString().replace(AwsS3Config.UPLOAD_BUCKET + "/", "") + ".pdf";

        String clienteBucket = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.NOTA_DEBITO_BUCKET + "/" + AwsS3Config.CLIENTE_BUCKET + "/" + notaDebitoEntity.getEstabelecimento();
        String clienteFilename = notaDebitoEntity.getCaminhoPDF().replace(AwsS3Config.UPLOAD_BUCKET + "/", "");

        documentService.copyFileToBucket(fornecedorBucket, fornecedorFilename, clienteBucket, clienteFilename);
        log.info(String.format("Documento %s copiado para o bucket do cliente", notaDebitoEntity.getNumeroNota()));
    }

    public void copyFaturaToFaturaBucket(FaturaEntity faturaEntity) {
        String fornecedorBucket = awsS3Config.getBaseBucketName().replace("//", "") + "/" + AwsS3Config.UPLOAD_BUCKET;
        String fornecedorFilename = faturaEntity.getUpload().getId().toString().replace(AwsS3Config.UPLOAD_BUCKET + "/", "") + ".pdf";

        String clienteBucket = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.FATURA_BUCKET + "/" + AwsS3Config.CLIENTE_BUCKET + "/" + faturaEntity.getEstabelecimento();
        String clienteFilename = faturaEntity.getCaminhoPDF().replace(AwsS3Config.UPLOAD_BUCKET + "/", "");

        documentService.copyFileToBucket(fornecedorBucket, fornecedorFilename, clienteBucket, clienteFilename);
        log.info(String.format("Documento %s copiado para o bucket do cliente", faturaEntity.getNumeroFatura()));
    }

    public static String buildFaturaCaminhoPdf(String fornecedorId, String numeroFatura) {
        String numero = numeroFatura.replaceAll("/", "_");
        return "fatura_" + fornecedorId + "_" + StringUtils.leftPad(numero, 9, "0") + ".pdf";
    }

    public static String resolveFaturaPdfFilename(String caminhoPdf) {
        if (caminhoPdf == null || caminhoPdf.isBlank()) {
            return caminhoPdf;
        }
        String normalized = caminhoPdf.replace("\\", "/");
        String prefix = AwsS3Config.FATURA_BUCKET + "/";
        if (normalized.startsWith(prefix)) {
            return normalized.substring(prefix.length());
        }
        if (normalized.contains("/")) {
            return normalized.substring(normalized.lastIndexOf('/') + 1);
        }
        return normalized;
    }

    public void copyNotaCobrancaToBucket(NotaCobrancaEntity notaCobrancaEntity) {
        String fornecedorBucket = awsS3Config.getBaseBucketName().replace("//", "") + "/" + AwsS3Config.UPLOAD_BUCKET;
        String fornecedorFilename = notaCobrancaEntity.getUpload().getId().toString().replace(AwsS3Config.UPLOAD_BUCKET + "/", "") + ".pdf";

        String clienteBucket = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.NOTA_COBRANCA_BUCKET + "/" + AwsS3Config.CLIENTE_BUCKET + "/" + notaCobrancaEntity.getEstabelecimento();
        String clienteFilename = notaCobrancaEntity.getCaminhoPDF().replace(AwsS3Config.UPLOAD_BUCKET + "/", "");

        documentService.copyFileToBucket(fornecedorBucket, fornecedorFilename, clienteBucket, clienteFilename);
        log.info(String.format("Documento %s copiado para o bucket do cliente", notaCobrancaEntity.getNumeroNota()));
    }

    public static String buildNotaCobrancaCaminhoPdf(String fornecedorId, String numeroNota) {
        String numero = numeroNota.replaceAll("/", "_");
        return "nota_cobranca_" + fornecedorId + "_" + StringUtils.leftPad(numero, 9, "0") + ".pdf";
    }

    public static String resolveNotaCobrancaPdfFilename(String caminhoPdf) {
        if (caminhoPdf == null || caminhoPdf.isBlank()) {
            return caminhoPdf;
        }
        String normalized = caminhoPdf.replace("\\", "/");
        String prefix = AwsS3Config.NOTA_COBRANCA_BUCKET + "/";
        if (normalized.startsWith(prefix)) {
            return normalized.substring(prefix.length());
        }
        if (normalized.contains("/")) {
            return normalized.substring(normalized.lastIndexOf('/') + 1);
        }
        return normalized;
    }

    public File exportExcel(UploadFilter uploadFilter) throws Exception {
        List<UploadEntity> uploadEntityList = search(uploadFilter);
        if (uploadEntityList.isEmpty()) {
            return null;
        }

        UploadEntityToUploadDTO uploadEntityToUploadDTO = new UploadEntityToUploadDTO();
        List<UploadDTO> uploadDTOList = new ArrayList<>();
        for (UploadEntity upload : uploadEntityList) {
            uploadDTOList.add(uploadEntityToUploadDTO.transform(upload));
        }
        return new ExcelFileCreator().createFile(uploadDTOList,
                String.format("nfse_%s.xlsx", dateFormat.format(new Date())));
    }

    public File downloadNFSe(UploadFilter uploadFilter) {
        List<UploadEntity> uploadEntityList = this.search(uploadFilter);

        if (uploadEntityList == null || uploadEntityList.isEmpty()) return null;

        Map<String, List<String>> filesHashMap = new HashMap<>();
        List<String> fileList;
        String bucketName;
        for (UploadEntity upload : uploadEntityList) {
            bucketName = awsS3Config.getBaseBucketName() + "/upload";

            fileList = filesHashMap.get(bucketName);
            if (fileList == null) fileList = new ArrayList<>();
            fileList.add(upload.getId().toString() + ".pdf");

            filesHashMap.put(bucketName, fileList);
        }
        return this.documentService.downloadZipFile(filesHashMap);
    }

    public boolean reprocessUploadedFile(String uploadId, MultipartFile fileToUpload) {
        log.info("Send file to S3 for reprocessing");
        log.info(String.format("Sending file %s to S3 with %s bytes", fileToUpload.getOriginalFilename(), fileToUpload.getSize()));
        String originalFilename = Objects.requireNonNull(fileToUpload.getOriginalFilename());
        String filenameToSend = uploadId
                .concat(originalFilename.substring(originalFilename.length() - 4));
        try {
            log.info(String.format("Sending file %s to S3 as %s", fileToUpload.getOriginalFilename(), filenameToSend));
            String prestadorBucket = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.UPLOAD_BUCKET;
            this.documentService.sendFileToS3(fileToUpload, filenameToSend.toLowerCase(), prestadorBucket);
        } catch (Exception e) {
            log.error(e.getMessage());
            return false;
        }
        return true;
    }

    public UploadEntity updateStatus(UUID uploadId, UploadDTO uploadDTO) {
        Optional<UploadEntity> optionalUpload = findById(uploadId);
        if (optionalUpload.isPresent()) {
            MensagemEntity mensagem = null;
            if (uploadDTO.getMensagem() != null && uploadDTO.getMensagem().getCodigo() != null) {
                mensagem = mensagemService.get(uploadDTO.getMensagem().getCodigo());
            }

            UploadEntity upload = optionalUpload.get();
            upload.setSituacao(UploadStatus.valueOf(uploadDTO.getSituacao()));
            upload.setMensagem(mensagem);
            upload.setObservacao(null);
            if (mensagem != null) {
                upload.setObservacao(mensagem.getCodigo() + " - " + mensagem.getDescricao());
            }
            upload.setIndExcluir(uploadDTO.getIndExcluir());
            return uploadRepository.save(upload);
        }
        return null;
    }

    public Page<UploadEntity> searchParaAnalise(UploadFilter filter, Pageable pageable) {
        return uploadRepository.searchParaAnalise(filter, pageable);
    }

    public boolean reprocessarViaId(String uploadId) {
        try {
            UUID id = UUID.fromString(uploadId);
            UploadEntity upload = uploadRepository.findById(id).orElse(null);
            if (upload == null) return false;

            String filename = upload.getId().toString() + ".pdf";
            String bucketname = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.UPLOAD_BUCKET;

            File pdf = documentService.downloadPdfFile(bucketname, filename);
            if (pdf == null || !pdf.exists()) return false;

            // 🔁 Reexecutar a lógica de extração da nota
            try {
                MultipartFile multipartFile = new FileToMultipartFile(pdf, "application/pdf");
                this.documentService.sendFileToS3(multipartFile, filename, bucketname);
            } catch (Exception e) {
                // Se falhar de novo, atualiza com erro
                upload.setSituacao(UploadStatus.REJECTED);
                MensagemEntity mensagem = new MensagemEntity();
                mensagem.setCodigo("ERRO_LEITURA");
                mensagem.setDescricao("Falha ao processar o PDF: " + e.getMessage());
                upload.setMensagem(mensagem);
                uploadRepository.save(upload);
            }

            return true;

        } catch (Exception e) {
            log.error("Erro ao reprocessar upload {}: {}", uploadId, e.getMessage(), e);
            return false;
        }
    }

}
