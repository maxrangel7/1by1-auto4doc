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
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectWriter;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.dataformat.csv.CsvMapper;
import com.fasterxml.jackson.dataformat.csv.CsvSchema;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.extern.slf4j.Slf4j;
import org.joda.time.DateTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class NFSeService {

    private final NFSeRepository nfSeRepository;
    private final SumarioRepository sumarioRepository;
    private final DocumentService documentService;
    private final UploadRepository uploadRepository;

    @Value("${cloud.aws.s3.bucketname}")
    private String bucketName;

    public NFSeService(NFSeRepository nfSeRepository, SumarioRepository sumarioRepository, DocumentService documentService, UploadRepository uploadRepository) {
        this.nfSeRepository = nfSeRepository;
        this.sumarioRepository = sumarioRepository;
        this.documentService = documentService;
        this.uploadRepository = uploadRepository;
    }


    public Page<NFSeEntity> search(NFSeFilter nfSeFilter, Pageable pageable) {
        return nfSeRepository.search(nfSeFilter, pageable);
    }

    public File exportExcel(NFSeFilter nfSeFilter) throws Exception {
        List<NFSeEntity> nfSeEntityList = nfSeRepository.search(nfSeFilter);

        DateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
        String filename = String.format("NFSe_%s.xls", dateFormat.format(new Date()));

        return new ExcelFileCreator().createFile(nfSeEntityList, filename);
    }

    public File exportCSV(NFSeFilter nfSeFilter) throws Exception {
        List<NFSeEntity> nfSeEntityList = nfSeRepository.search(nfSeFilter);

        /*ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);

        JsonNode jsonTree = mapper.valueToTree(nfSeEntityList);

        CsvSchema.Builder csvSchemaBuilder = CsvSchema.builder();
        csvSchemaBuilder.disableQuoteChar();
        csvSchemaBuilder.setColumnSeparator(';');

        JsonNode firstObject = jsonTree.elements().next();
        firstObject.fieldNames().forEachRemaining(csvSchemaBuilder::addColumn);
        CsvSchema csvSchema = csvSchemaBuilder.build().withHeader();*/

        DateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
        String filename = String.format("NFSe_%s.xls", dateFormat.format(new Date()));



/*
        CsvMapper csvMapper = new CsvMapper();
        csvMapper.writerFor(JsonNode.class)
                .with(csvSchema)
                .writeValue(new File("src/main/resources/orderLines.csv"), jsonTree);
*/


        // create mapper and schema
        CsvMapper mapper = new CsvMapper();
        CsvSchema schema = mapper.schemaFor(NFSeEntity.class);
        schema = schema.withColumnSeparator(';');

        // output writer
        ObjectWriter myObjectWriter = mapper.writer(schema);
        File tempFile = new File("users.csv");
        FileOutputStream tempFileOutputStream = new FileOutputStream(tempFile);
        BufferedOutputStream bufferedOutputStream = new BufferedOutputStream(tempFileOutputStream, 1024);
        OutputStreamWriter writerOutputStream = new OutputStreamWriter(bufferedOutputStream, "UTF-8");
        myObjectWriter.writeValue(writerOutputStream, nfSeEntityList);

        return new ExcelFileCreator().createFile(nfSeEntityList, filename);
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
        for (MultipartFile file : filesToUpload) {
            UploadEntity upload = createBaseUploadEntity(user, file);
            upload = uploadRepository.save(upload);
            String filenameToSend = upload.getUsuario().concat(upload.getDataEnvio()).concat(".pdf");

            PutObjectResult result = this.documentService.sendFileToS3(file, filenameToSend, bucketName);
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

    public File downloadNFSe(List<String> filesToDownload) {
        return this.documentService.download(filesToDownload, bucketName);
    }

    public NFSeEntity createNFSeByUpload(JsonNode root, String processId) {
        NFSeEntity nfse = new NFSeEntity();
        nfse.setArquivoPDF(processId + ".pdf");
        Iterator<Map.Entry<String, JsonNode>> elementsIterator = root.fields();
        while (elementsIterator.hasNext()) {
            Map.Entry<String, JsonNode> field = elementsIterator.next();
            if (field.getKey().equals("Número da Nota")) {
                nfse.setNumeroNota(root.get(field.getKey()).asLong());
            }
            if (field.getKey().equals("Código do Serviço")) {
                String codigoServico = root.get(field.getKey()).asText().split(" ")[0];
                //ServicoEntity servico = servicoRepository.findById(codigoServico).orElseThrow(() -> new Exception("Serviço não encontrado"));
                nfse.setServico(codigoServico);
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
