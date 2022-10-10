package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.config.AwsS3Config;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.SumarioEntity;
import br.com.onebyone.auto4doc.db.entity.UploadEntity;
import br.com.onebyone.auto4doc.db.model.UploadStatus;
import br.com.onebyone.auto4doc.db.repository.NFSeFilter;
import br.com.onebyone.auto4doc.db.repository.NFSeRepository;
import br.com.onebyone.auto4doc.db.repository.SumarioRepository;
import br.com.onebyone.auto4doc.util.ExcelFileCreator;
import com.amazonaws.services.s3.AmazonS3;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class NFSeService {

    private final NFSeRepository nfSeRepository;
    private final SumarioRepository sumarioRepository;
    private final DocumentService documentService;

    public NFSeService(NFSeRepository nfSeRepository,
                       SumarioRepository sumarioRepository,
                       DocumentService documentService) {
        this.nfSeRepository = nfSeRepository;
        this.sumarioRepository = sumarioRepository;
        this.documentService = documentService;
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

    /**
     * Download de arquivo por filtro
     * Se tem lista de ids, desconsidera o filtro por atributos
     * @param nfseFilter {@link NFSeFilter}
     * @return arquivo zip com notas
     */
    public File downloadNFSe(NFSeFilter nfseFilter) {
        List<NFSeEntity> nfses;
        if(nfseFilter.getIds() != null) {
            nfses = this.nfSeRepository.findByIdIn(nfseFilter.getIds());
        } else {
            nfses = this.search(nfseFilter);
        }
        List<String> filenames = nfses.stream().map(NFSeEntity::getCaminhoPDF).collect(Collectors.toList());
        if(filenames.isEmpty()) {
            return null;
        }
        String bucketName = AwsS3Config.TOMADOR_BUCKET + "/" + nfses.get(0).getEstabelecimento();
        return this.documentService.download(filenames, bucketName);
    }

    public SumarioEntity porEstabelecimento(String codigoEstabelecimento, String periodoDe, String periodoAte) {
        return sumarioRepository.porEstabelecimento(codigoEstabelecimento, periodoDe, periodoAte);
    }
}