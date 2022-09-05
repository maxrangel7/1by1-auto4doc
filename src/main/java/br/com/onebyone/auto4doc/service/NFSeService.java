package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.*;
import br.com.onebyone.auto4doc.db.repository.NFSeFilter;
import br.com.onebyone.auto4doc.db.repository.NFSeRepository;
import br.com.onebyone.auto4doc.db.repository.SumarioRepository;
import br.com.onebyone.auto4doc.db.repository.dynamodb.UploadRepository;
import br.com.onebyone.auto4doc.util.ExcelFileCreator;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import com.amazonaws.services.s3.model.PutObjectResult;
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
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.Iterator;
import java.util.List;

@Slf4j
@Service
public class NFSeService {
    private final NFSeRepository nfSeRepository;
    private final SumarioRepository sumarioRepository;
    private final DocumentService documentService;
    private final UploadRepository uploadRepository;
    private final PrestadorService prestadorService;
    private final EstabelecimentoService estabelecimentoService;


    @Value("${cloud.aws.s3.bucketname}")
    private String bucketName;

    public NFSeService(NFSeRepository nfSeRepository,
                       SumarioRepository sumarioRepository,
                       DocumentService documentService,
                       UploadRepository uploadRepository,
                       PrestadorService prestadorService,
                       EstabelecimentoService estabelecimentoService) {
        this.nfSeRepository = nfSeRepository;
        this.sumarioRepository = sumarioRepository;
        this.documentService = documentService;
        this.uploadRepository = uploadRepository;
        this.prestadorService = prestadorService;
        this.estabelecimentoService = estabelecimentoService;
    }

    public Page<NFSeEntity> search(NFSeFilter nfSeFilter, Pageable pageable) {
        return nfSeRepository.search(nfSeFilter, pageable);
    }

    public List<NFSeEntity> search(NFSeFilter nfSeFilter) {
        return nfSeRepository.search(nfSeFilter);
    }

    public File exportExcel(NFSeFilter nfSeFilter) throws Exception {
        DateFormat dateFormat = new SimpleDateFormat("yyyyMMddHHmmss");
        List<NFSeEntity> nfSeEntityList = nfSeRepository.search(nfSeFilter);

        return new ExcelFileCreator().createFile(nfSeEntityList,
                String.format("NFSe_%s.xlsx", dateFormat.format(new Date())));
    }

    public File exportCSV(NFSeFilter nfSeFilter) throws Exception {
        DateFormat dateFormat = new SimpleDateFormat("yyyyMMddHHmmss");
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
                .writeValue(writerOutputStream, jsonTree);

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
    public void createNFSeFromSQS(@Payload JsonNode json, @Header(name = "processId") String processId) throws ParseException {
        log.info("Nota fiscal processada recebida da fila");
        if (json.size() == 0) {
            return;
        }
        NFSeEntity nfse = new NFSeEntity();
        PrestadorEntity prestador = new PrestadorEntity();
        EstabelecimentoEntity estabelecimento = new EstabelecimentoEntity();
        nfse.setArquivoPDF(processId + ".pdf");
        Iterator<JsonNode> expenseDocuments = json.get("ExpenseDocuments").elements();
        while (expenseDocuments.hasNext()) {
            Iterator<JsonNode> summaryFields = expenseDocuments.next().get("SummaryFields").elements();
            associateLabelToAttribute(summaryFields, nfse, prestador, estabelecimento);
        }
        UploadEntity uploadEntity = uploadRepository.findById(processId).orElse(new UploadEntity());
        uploadEntity.setSituacao("Processado");
        uploadRepository.save(uploadEntity);
        log.info(nfse.toString());
        log.info(prestador.toString());
        log.info(estabelecimento.toString());
        prestadorService.save(prestador);
        estabelecimentoService.save(estabelecimento);
        saveNFSe(nfse);
    }

    private void associateLabelToAttribute(Iterator<JsonNode> summaryFields,
                                             NFSeEntity nfse,
                                             PrestadorEntity prestador,
                                             EstabelecimentoEntity estabelecimento) {
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        while (summaryFields.hasNext()) {
            JsonNode summaryField = summaryFields.next();

            String label;

            if (summaryField.has("LabelDetection")) {
                label = Normalizer.normalize(summaryField.get("LabelDetection").get("Text").asText(), Normalizer.Form.NFD).toLowerCase();
            } else {
                label = summaryField.get("Type").get("Text").asText();
            }

            if (TextSimilarityComparator.findSimilarity("número nota", label) > 0.80) {
                nfse.setNumeroNota(Long.valueOf(summaryField.get("ValueDetection").get("Text").asText()));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("data hora emissao", label) > 0.80) {
                nfse.setDhEmissao(LocalDate.parse(summaryField.get("ValueDetection").get("Text").asText(), dateFormat));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("codigo verificacao", label) > 0.80) {
                nfse.setCodigoVerificacao(summaryField.get("ValueDetection").get("Text").asText());
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("cpf/cnpj", label) > 0.80) {
                if (prestador.getCpfCnpj() == null) {
                    prestador.setCpfCnpj(summaryField.get("ValueDetection").get("Text").asText());
                } else {
                    estabelecimento.setCpfCnpj(summaryField.get("ValueDetection").get("Text").asText());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("nome/razao social", label) > 0.80) {
                if (prestador.getNome() == null) {
                    prestador.setNome(summaryField.get("ValueDetection").get("Text").asText());
                    nfse.setPrestador(prestador.getNome());
                } else {
                    estabelecimento.setNome(summaryField.get("ValueDetection").get("Text").asText());
                    nfse.setEstabelecimento(estabelecimento.getNome());
                }
                continue;
            }
            if (TextSimilarityComparator.findSimilarity("valor total servico", label) > 0.80) {
                String value = summaryField.get("ValueDetection").get("Text").asText().split(" ")[1];
                nfse.setValorServico(Double.parseDouble(value));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("codigo servico", label) > 0.80 ||
                    TextSimilarityComparator.findSimilarity("servico prestado", label) > 0.80) {
                nfse.setServico(summaryField.get("ValueDetection").get("Text").asText().split(" ")[0]);
            }
        }
    }

    public SumarioEntity porEstabelecimento(String codigoEstabelecimento, String periodoDe, String periodoAte) {
        return sumarioRepository.porEstabelecimento(codigoEstabelecimento, periodoDe, periodoAte);
    }


    public Page<UploadEntity> listUploadStatus(String usuario, Pageable pageable) {
        return uploadRepository.findByUsuario(usuario, pageable);
    }
}