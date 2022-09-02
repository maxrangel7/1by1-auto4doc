package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.SumarioEntity;
import br.com.onebyone.auto4doc.db.entity.UploadEntity;
import br.com.onebyone.auto4doc.db.repository.NFSeFilter;
import br.com.onebyone.auto4doc.db.repository.NFSeRepository;
import br.com.onebyone.auto4doc.db.repository.SumarioRepository;
import br.com.onebyone.auto4doc.db.repository.dynamodb.UploadRepository;
import br.com.onebyone.auto4doc.util.ExcelFileCreator;
import com.amazonaws.services.s3.model.PutObjectResult;
import com.amazonaws.services.textract.model.AnalyzeExpenseResult;
import com.amazonaws.services.textract.model.ExpenseDocument;
import com.amazonaws.services.textract.model.ExpenseField;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.dataformat.csv.CsvMapper;
import com.fasterxml.jackson.dataformat.csv.CsvSchema;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.awspring.cloud.messaging.listener.SqsMessageDeletionPolicy;
import io.awspring.cloud.messaging.listener.annotation.SqsListener;
import lombok.extern.slf4j.Slf4j;
import org.joda.time.DateTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.util.*;

import static java.text.Normalizer.Form.NFD;

@Slf4j
@Service
public class NFSeService {
    private final DateFormat dateFormat = new SimpleDateFormat("yyyyMMddHHmmss");
    private final NFSeRepository nfSeRepository;
    private final SumarioRepository sumarioRepository;
    private final DocumentService documentService;
    private final UploadRepository uploadRepository;

    private final ObjectMapper objectMapper;

    @Value("${cloud.aws.s3.bucketname}")
    private String bucketName;

    public NFSeService(NFSeRepository nfSeRepository, SumarioRepository sumarioRepository, DocumentService documentService, UploadRepository uploadRepository, ObjectMapper objectMapper) {
        this.nfSeRepository = nfSeRepository;
        this.sumarioRepository = sumarioRepository;
        this.documentService = documentService;
        this.uploadRepository = uploadRepository;
        this.objectMapper = objectMapper;
    }

    public Page<NFSeEntity> search(NFSeFilter nfSeFilter, Pageable pageable) {
        return nfSeRepository.search(nfSeFilter, pageable);
    }

    public List<NFSeEntity> search(NFSeFilter nfSeFilter) {
        return nfSeRepository.search(nfSeFilter);
    }

    public File exportExcel(NFSeFilter nfSeFilter) throws Exception {
        List<NFSeEntity> nfSeEntityList = nfSeRepository.search(nfSeFilter);

        return new ExcelFileCreator().createFile(nfSeEntityList,
                String.format("NFSe_%s.xlsx", dateFormat.format(new Date())));
    }

    public File exportCSV(NFSeFilter nfSeFilter) throws Exception {
        List<NFSeEntity> nfSeEntityList = nfSeRepository.search(nfSeFilter);

        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);

        JsonNode jsonTree = mapper.valueToTree(nfSeEntityList);

        CsvSchema.Builder csvSchemaBuilder = CsvSchema.builder();
        csvSchemaBuilder.disableQuoteChar();
        csvSchemaBuilder.setColumnSeparator(';');

        JsonNode firstObject = jsonTree.elements().next();
        firstObject.fieldNames().forEachRemaining(csvSchemaBuilder::addColumn);
        CsvSchema csvSchema = csvSchemaBuilder.build().withHeader();

        File tempFile = new File(String.format("NFSe_%s.csv", dateFormat.format(new Date())));
        FileOutputStream tempFileOutputStream = new FileOutputStream(tempFile);
        BufferedOutputStream bufferedOutputStream = new BufferedOutputStream(tempFileOutputStream, 1024);
        OutputStreamWriter writerOutputStream = new OutputStreamWriter(bufferedOutputStream, StandardCharsets.UTF_8);

        CsvMapper csvMapper = new CsvMapper();
        csvMapper.writerFor(JsonNode.class)
                .with(csvSchema)
                .writeValue(writerOutputStream, jsonTree );

        return tempFile;
    }

    public NFSeEntity saveNFSe(NFSeEntity NFSeEntity) {
        try {
            return nfSeRepository.save(NFSeEntity);
        } catch (Exception ex) {
            log.error(ex.getMessage());
            return null;
        }
    }

    public boolean sendNFSeToS3(String user, MultipartFile[] filesToUpload) {
        log.info("Sending files to S3");
        for (MultipartFile file : filesToUpload) {
            log.info(String.format("Sending file %s to S3", file.getOriginalFilename()));
            UploadEntity upload = createBaseUploadEntity(user, file);
            upload = uploadRepository.save(upload);
            String filenameToSend = upload.getId().concat(".pdf");
            log.info(String.format("Sending file %s to S3 as %s", file.getOriginalFilename(), filenameToSend));

            PutObjectResult result = this.documentService.sendFileToS3(file, filenameToSend, bucketName);
            log.info(result.toString());
            if (result.getETag() == null) {
                upload.setSituacao("Rejeitado");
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
        upload.setSituacao("Processando");
        return upload;
    }

    public File downloadNFSe(NFSeFilter nfseFilter) {
        List<NFSeEntity> nfses = this.search(nfseFilter);
        return this.documentService.download(nfses, bucketName);
    }

    @SqsListener(value = "${auto4doc.queue.entrada}", deletionPolicy = SqsMessageDeletionPolicy.ON_SUCCESS)
    public NFSeEntity createNFSeFromSQS(@Payload AnalyzeExpenseResult result, @Header(name = "processId") String processId) {
        log.info(String.format("result: %s, processId: %s", result, processId));
        if(result == null) {
            return null;
        }
        NFSeEntity nfse = new NFSeEntity();
        nfse.setArquivoPDF(processId + ".pdf");
        for (ExpenseDocument expenseDocument : result.getExpenseDocuments()) {
            for(ExpenseField expenseField : expenseDocument.getSummaryFields()) {
                String label = Normalizer.normalize(expenseField.getLabelDetection().getText(), NFD).toLowerCase();
                Set<String> words = new HashSet<>(Arrays.asList(label.split(" ")));
                if (words.containsAll(Arrays.asList("numero", "nota"))) {
                    nfse.setNumeroNota(Long.valueOf(expenseField.getValueDetection().getText()));
                }
                if (words.containsAll(Arrays.asList("codigo", "servico")) || words.containsAll(Arrays.asList("servico", "prestado"))) {
                    nfse.setServico(expenseField.getValueDetection().getText().split(" ")[0]);
                }
            }
        }
        UploadEntity uploadEntity = uploadRepository.findById(processId).orElse(new UploadEntity());
        uploadEntity.setSituacao("Processado");
        uploadRepository.save(uploadEntity);
        return saveNFSe(nfse);
    }

    public SumarioEntity porEstabelecimento(String codigoEstabelecimento, String periodoDe, String periodoAte) {
        return sumarioRepository.porEstabelecimento(codigoEstabelecimento, periodoDe, periodoAte);
    }


    public Page<UploadEntity> listUploadStatus(String usuario, Pageable pageable) {
        return uploadRepository.findByUsuario(usuario, pageable);
    }
}
