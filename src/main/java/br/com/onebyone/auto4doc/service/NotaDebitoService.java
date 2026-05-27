package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.config.AwsS3Config;
import br.com.onebyone.auto4doc.db.entity.*;
import br.com.onebyone.auto4doc.db.model.*;
import br.com.onebyone.auto4doc.db.repository.NotaDebitoFilter;
import br.com.onebyone.auto4doc.db.repository.NotaDebitoRepository;
import br.com.onebyone.auto4doc.db.repository.UploadRepository;
import br.com.onebyone.auto4doc.db.repository.SumarioRepository;
import br.com.onebyone.auto4doc.model.*;
import br.com.onebyone.auto4doc.model.transformation.NotaDebitoEntityToNotaDebitoDTO;
import br.com.onebyone.auto4doc.model.transformation.NotaDebitoEntityToNotaDebitoFlatDTO;
import br.com.onebyone.auto4doc.util.ExcelFileCreator;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.dataformat.csv.CsvMapper;
import com.fasterxml.jackson.dataformat.csv.CsvSchema;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.core.NestedExceptionUtils;

import javax.mail.MessagingException;
import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Future;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Slf4j
@Service
public class NotaDebitoService {
    private final DateFormat dateFormat = new SimpleDateFormat("yyyyMMdd");
    private final NotaDebitoRepository notaDebitoRepository;
    private final UploadRepository uploadRepository;
    private final NotaDebitoHistoricoService notaDebitoHistoricoService;
    private final SumarioRepository sumarioRepository;
    private final EstabelecimentoService estabelecimentoService;
    private final FornecedorService fornecedorService;
    private final DocumentService documentService;
    private final UploadService uploadService;
    private final MensagemService mensagemService;
    private final EmailSenderService emailSenderService;
    private final UsuarioService usuarioService;
    private final AwsS3Config awsS3Config;

    private static final Map<String, Future<String>> CACHE_ESTABELECIMENTO = new ConcurrentHashMap<>();

    public NotaDebitoService(NotaDebitoRepository notaDebitoRepository, UploadRepository uploadRepository, NotaDebitoHistoricoService notaDebitoHistoricoService,
                        SumarioRepository sumarioRepository, EstabelecimentoService estabelecimentoService, FornecedorService fornecedorService,
                        DocumentService documentService, UploadService uploadService, MensagemService mensagemService, EmailSenderService emailSenderService, UsuarioService usuarioService, AwsS3Config awsS3Config) {
        this.notaDebitoRepository = notaDebitoRepository;
        this.uploadRepository = uploadRepository;
        this.notaDebitoHistoricoService = notaDebitoHistoricoService;
        this.sumarioRepository = sumarioRepository;
        this.estabelecimentoService = estabelecimentoService;
        this.fornecedorService = fornecedorService;
        this.documentService = documentService;
        this.uploadService = uploadService;
        this.mensagemService = mensagemService;
        this.emailSenderService = emailSenderService;
        this.usuarioService = usuarioService;
        this.awsS3Config = awsS3Config;
    }

    public Page<NotaDebitoDTO> search(NotaDebitoFilter notaDebitoFilter, Pageable pageable) {
        setFilterEstabelecimentos(notaDebitoFilter);

        // Get paged data
        Page<NotaDebitoEntity> notaDebitoEntityPage = notaDebitoRepository.search(notaDebitoFilter, pageable);

        // Generate new list
        List<NotaDebitoDTO> notaDebitoDTOList = new ArrayList<>();
        NotaDebitoDTO notaDebitoDTO;
        for (NotaDebitoEntity notaDebitoEntity : notaDebitoEntityPage.getContent()) {
            notaDebitoDTO = new NotaDebitoEntityToNotaDebitoDTO().transform(notaDebitoEntity);

            // Set pagador
            EstabelecimentoEntity estabelecimento =
                    estabelecimentoService.findById(notaDebitoEntity.getEstabelecimento()).orElse(null);
            TomadorDTO estabelecimentoDTO = TomadorDTO
                    .builder()
                    .cpf_cnpj(notaDebitoEntity.getEstabelecimento())
                    .nome(estabelecimento != null ? estabelecimento.getNome() : null)
                    .build();
            notaDebitoDTO.setEstabelecimento(estabelecimentoDTO);

            // Set beneficario
            AgenteEntity AgenteEntity = fornecedorService.findById(notaDebitoEntity.getFornecedor()).orElse(null);
            FornecedorDTO fornecedorDTO =
                    FornecedorDTO
                            .builder()
                            .cpf_cnpj(notaDebitoEntity.getFornecedor())
                            .nome(AgenteEntity != null ? AgenteEntity.getNome() : null)
                            .build();
            notaDebitoDTO.setFornecedor(fornecedorDTO);

            notaDebitoDTOList.add(notaDebitoDTO);
        }

        // return new PageImpl
        return new PageImpl<>(notaDebitoDTOList, pageable, notaDebitoEntityPage.getTotalElements());
    }

    public List<NotaDebitoEntity> search(NotaDebitoFilter notaDebitoFilter) {
        setFilterEstabelecimentos(notaDebitoFilter);
        return notaDebitoRepository.search(notaDebitoFilter);
    }

    public NotaDebitoDTOList integration(NotaDebitoFilter notaDebitoFilter) {
        setFilterEstabelecimentos(notaDebitoFilter);
        List<NotaDebitoEntity> notaDebitoEntities = notaDebitoRepository.search(notaDebitoFilter);

        List<NotaDebitoDTO> notaDebitoDTOList = new ArrayList<>();

        for (NotaDebitoEntity notaDebito : notaDebitoEntities) {
            notaDebitoDTOList.add(new NotaDebitoEntityToNotaDebitoDTO().transform(notaDebito));
        }
        return NotaDebitoDTOList.builder().dtoList(notaDebitoDTOList).build();
    }

    private void setFilterEstabelecimentos(NotaDebitoFilter notaDebitoFilter) {
        if (notaDebitoFilter.getEstabelecimento() == null) {
            List<EstabelecimentoEntity> estabelecimentoEntities =
                    estabelecimentoService.getEstabelecimentos(notaDebitoFilter.getEmpresa());

            List<String> estabelecimentos = new ArrayList<>();
            for (EstabelecimentoEntity record : estabelecimentoEntities) {
                estabelecimentos.add(record.getId());
            }
            notaDebitoFilter.setEstabelecimentos(estabelecimentos);
        }
    }

    public File exportExcel(NotaDebitoFilter notaDebitoFilter) throws Exception {
        setFilterEstabelecimentos(notaDebitoFilter);
        List<NotaDebitoEntity> notaDebitoEntityList = notaDebitoRepository.search(notaDebitoFilter);
        if (notaDebitoEntityList.isEmpty()) {
            return null;
        }

        List<NotaDebitoFlatDTO> notaDebitoFlatDTOS = new ArrayList<>();

        for (NotaDebitoEntity notaDebito : notaDebitoEntityList) {
            notaDebitoFlatDTOS.add(new NotaDebitoEntityToNotaDebitoFlatDTO().transform(notaDebito));
        }

        return new ExcelFileCreator().createLargeFile(notaDebitoFlatDTOS,
                String.format("nota_debito_%s.xlsx", dateFormat.format(new Date())));
    }

    public File exportCSV(NotaDebitoFilter notaDebitoFilter) throws Exception {
        List<NotaDebitoEntity> notaDebitoEntityList = search(notaDebitoFilter);

        if (notaDebitoEntityList.isEmpty()) {
            return null;
        }

        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);

        JsonNode jsonTree = mapper.valueToTree(notaDebitoEntityList);

        CsvSchema.Builder csvSchemaBuilder = CsvSchema.builder();
        csvSchemaBuilder.disableQuoteChar();
        csvSchemaBuilder.setColumnSeparator(';');

        JsonNode firstObject = jsonTree.elements().next();
        firstObject.fieldNames().forEachRemaining(csvSchemaBuilder::addColumn);
        CsvSchema csvSchema = csvSchemaBuilder.build().withHeader();

        File tempFile = new File(String.format("nota_debito_%s.csv", dateFormat.format(new Date())));
        FileOutputStream tempFileOutputStream = new FileOutputStream(tempFile);
        BufferedOutputStream bufferedOutputStream = new BufferedOutputStream(tempFileOutputStream, 1024);
        OutputStreamWriter writerOutputStream = new OutputStreamWriter(bufferedOutputStream, StandardCharsets.UTF_8);

        CsvMapper csvMapper = new CsvMapper();
        csvMapper.writerFor(JsonNode.class)
                .with(csvSchema)
                .writeValue(writerOutputStream, jsonTree);

        return tempFile;
    }

    public void saveNotaDebito(NotaDebitoEntity notaDebitoEntity) {
        try {
            notaDebitoRepository.save(notaDebitoEntity);
        } catch (Exception ex) {
            log.error(ex.getMessage());
            throw new RuntimeException(NestedExceptionUtils.getMostSpecificCause(ex).getMessage());
        }
    }

    public void saveNotaDebitoHistorico(Long notaDebitoId, String historico, String origem, LocalDateTime dhHistorico) {
        notaDebitoHistoricoService.save(notaDebitoId, historico, origem, dhHistorico);
    }

    public File getPdfFile(Long id) {
        Optional<NotaDebitoEntity> notaDebitoEntityOptional = this.notaDebitoRepository.findById(id);
        if (notaDebitoEntityOptional.isPresent()) {
            String filename = notaDebitoEntityOptional.get().getCaminhoPDF();
            String bucketname = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.NOTA_DEBITO_BUCKET + "/" + AwsS3Config.FORNECEDOR_BUCKET + "/" + notaDebitoEntityOptional.get().getEstabelecimento();
            return documentService.downloadPdfFile(bucketname, filename);
        } else {
            return null;
        }
    }

    public File getHistoricoPdfFile(Long id) {
        Optional<NotaDebitoHistoricoEntity> optionalNotaDebitoHistorico = this.notaDebitoHistoricoService.findById(id);
        if (optionalNotaDebitoHistorico.isPresent()) {
            String bucketname = null;
            Optional<NotaDebitoEntity> optionalNotaDebitoEntity = this.notaDebitoRepository.findById(optionalNotaDebitoHistorico.get().getNotaId());
            if (optionalNotaDebitoEntity.isPresent()) {
                bucketname = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.NOTA_DEBITO_BUCKET + "/" + AwsS3Config.FORNECEDOR_BUCKET + "/" + optionalNotaDebitoEntity.get().getEstabelecimento();
            }
            return documentService.downloadPdfFile(bucketname, null);
        }
        return null;
    }

    public String getXML(Long id) {
        String result = null;
        Optional<NotaDebitoEntity> notaDebitoEntityOptional = this.notaDebitoRepository.findById(id);
        if (notaDebitoEntityOptional.isPresent()) {
            NotaDebitoDTO notaDebitoDTO = new NotaDebitoEntityToNotaDebitoDTO().transform(notaDebitoEntityOptional.get());
            result = notaDebitoDTO.asXmlString();
        }
        return result;
    }

    public File getXMLFile(Long id) {
        File result = null;
        Optional<NotaDebitoEntity> notaDebitoEntityOptional = this.notaDebitoRepository.findById(id);
        if (notaDebitoEntityOptional.isPresent()) {
            NotaDebitoDTO notaDebitoDTO = new NotaDebitoEntityToNotaDebitoDTO().transform(notaDebitoEntityOptional.get());

            //File tempFile = null;
            try {
                result = File.createTempFile("tmp", null);
                FileOutputStream fos = new FileOutputStream(result);
                fos.write(notaDebitoDTO.asXmlString().getBytes(StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        return result;
    }

    public NotaDebitoDTO getNotaDebitoDTO(Long id) {
        NotaDebitoDTO result = null;
        Optional<NotaDebitoEntity> notaDebitoEntityOptional = this.notaDebitoRepository.findById(id);
        if (notaDebitoEntityOptional.isPresent()) {
            result = new NotaDebitoEntityToNotaDebitoDTO().transform(notaDebitoEntityOptional.get());
        }
        return result;
    }

    /**
     * Download de arquivo por filtro
     * Se tem lista de ids, desconsidera o filtro por atributos
     *
     * @param notaDebitoFilter {@link NotaDebitoFilter}
     * @return arquivo zip com notas
     */
    public File downloadNotaDebito(NotaDebitoFilter notaDebitoFilter) {
        List<NotaDebitoEntity> notaDebito;
        if (notaDebitoFilter.getIds() != null) {
            notaDebito = this.notaDebitoRepository.findByIdIn(notaDebitoFilter.getIds());
        } else {
            notaDebito = this.search(notaDebitoFilter);
        }
        if (notaDebito == null || notaDebito.isEmpty()) return null;

        Map<String, List<String>> filesHashMap = getFilesHashMap(notaDebito);
        return this.documentService.downloadZipFile(filesHashMap);
    }

    /**
     * Download de arquivo zip dos xmls retornados pelo filtro
     *
     * @param notaDebitoFilter {@link NotaDebitoFilter}
     * @return arquivo zip com notas
     */
    public File downloadNotaDebitoXmls(NotaDebitoFilter notaDebitoFilter) {
        log.info("DownloadNotaDebitoXmls: started - filter {}", notaDebitoFilter.toString());
        List<NotaDebitoEntity> notaDebito = this.search(notaDebitoFilter);

        if (notaDebito == null || notaDebito.isEmpty()) return null;

        File file = new File(String.format("auto4doc-%s.zip", dateFormat.format(new Date())));

        try (FileOutputStream destino = new FileOutputStream(file);
             ZipOutputStream saida = new ZipOutputStream(new BufferedOutputStream(destino)))
        {

            //Create folders - do not duplicate
            Set<String> uniqueList = new LinkedHashSet<>();
            for (NotaDebitoEntity nota : notaDebito) {
                uniqueList.add(nota.getEstabelecimento());
            }
            for (String folder : uniqueList) {
                saida.putNextEntry(new ZipEntry(folder + "/"));
            }


            String xmlString;
            for (NotaDebitoEntity nota : notaDebito) {
                String xmlFilename= nota.getEstabelecimento() + "/nota_debito-" + nota.getFornecedor() + "-" + nota.getNumero().replace("/", "-") + ".xml";
                saida.putNextEntry(new ZipEntry(xmlFilename));

                xmlString = new NotaDebitoEntityToNotaDebitoDTO().transform(nota).asXmlString();
                byte[] data = xmlString.getBytes();
                saida.write(data, 0, data.length);
                saida.closeEntry();
            }
        } catch (IOException e) {
            log.error("{} - filename = {}", e, file.getAbsolutePath());
        }
        log.info("DownloadNotaDebitoXmls: finished");
        return file;
    }

    private Map<String, List<String>> getFilesHashMap(List<NotaDebitoEntity> notaDebito) {
        Map<String, List<String>> filesHashMap = new HashMap<>();
        List<String> fileList;
        String bucketName;
        for (NotaDebitoEntity nota : notaDebito) {
            bucketName = awsS3Config.getBaseBucketName() + "/" + AwsS3Config.NOTA_DEBITO_BUCKET + "/" + AwsS3Config.FORNECEDOR_BUCKET + "/" + nota.getEstabelecimento();
            fileList = filesHashMap.get(bucketName);
            if (fileList == null) fileList = new ArrayList<>();
            fileList.add(nota.getCaminhoPDF());

            filesHashMap.put(bucketName, fileList);
        }
        return filesHashMap;
    }

    public Page<SumarioEntity> apuracao(EmpresaFilter empresaFilter, Pageable pageable) {
        DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        String empresa = empresaFilter.getEmpresa();
        String estabelecimento = empresaFilter.getEstabelecimento();
        String periodoRecDe = empresaFilter.getPeriodoRecDe().format(dateTimeFormatter);
        String periodoRecAte;
        if (empresaFilter.getPeriodoRecAte() == null) {
            periodoRecAte = LocalDate.now().format(dateTimeFormatter);
        } else {
            periodoRecAte = empresaFilter.getPeriodoRecAte().format(dateTimeFormatter);
        }

        if (estabelecimento != null) {
            return sumarioRepository.porEstabelecimento(estabelecimento, periodoRecDe, periodoRecAte, pageable);
        } else if (empresa != null) {
            List<EstabelecimentoEntity> estabelecimentoEntities = estabelecimentoService.getEstabelecimentos(empresa);

            List<String> listEstabelecimentos = new ArrayList<>();
            estabelecimentoEntities.forEach(
                    estabelecimentoEntity -> listEstabelecimentos.add(estabelecimentoEntity.getId()));
            return sumarioRepository.porEmpresa(listEstabelecimentos, periodoRecDe, periodoRecAte, pageable);
        } else {
            return sumarioRepository.porPeriodo(periodoRecDe, periodoRecAte, pageable);
        }
    }

    public File exportApuracaoExcel(EmpresaFilter empresaFilter) throws Exception {
        Page<SumarioEntity> sumarioPage = apuracao(empresaFilter, Pageable.unpaged());

        if (sumarioPage.getContent().isEmpty()) {
            return null;
        }
        return new ExcelFileCreator().createFile(sumarioPage.getContent(),
                String.format("sumario_%s.xlsx", dateFormat.format(new Date())));
    }

    public NotaDebitoEntity findById(Long id) {
        return this.notaDebitoRepository.findById(id).orElseThrow(IllegalArgumentException::new);
    }

    public NotaDebitoEntity findByUploadId(UUID id) {
        return this.notaDebitoRepository.findByUploadId(id).orElseThrow(IllegalArgumentException::new);
    }

    public void updateStatus(NotaDebitoEntity notaDebitoEntity, UpdateNotaDebitoDTO notaDebitoToUpdate) throws IllegalArgumentException, MessagingException {
        System.out.println("ENTROU NO UPDATE STATUS");
        // 1. Atualiza status
        if (notaDebitoToUpdate.getStatus() != null) {
            notaDebitoEntity.setStatus(UploadStatus.valueOf(notaDebitoToUpdate.getStatus()));
        }

        // 2. Atualiza mensagem
        boolean customMessage = false;
        boolean sendMail = false;
        if (notaDebitoToUpdate.getMensagem() != null && notaDebitoToUpdate.getMensagem().getCodigo() != null && (!notaDebitoToUpdate.getMensagem().getCodigo().equals("100"))) {
            MensagemEntity mensagemEntity = mensagemService.get(notaDebitoToUpdate.getMensagem().getCodigo());
            if (this.notEqual(notaDebitoEntity.getMensagem(), mensagemEntity)) {
                notaDebitoEntity.setMensagem(mensagemEntity);
                sendMail = true;
            }
            if (notaDebitoToUpdate.getMensagem().getCodigo().equals("999")) customMessage = true;
        } else {
            notaDebitoEntity.setMensagem(null);
        }

        // 3. Campos básicos

        if (notaDebitoToUpdate.getIndIntegrado() != null) {
            notaDebitoEntity.setIndIntegrado(notaDebitoToUpdate.getIndIntegrado());
        } else {
            notaDebitoEntity.setIndIntegrado("S");
        }

        if (notaDebitoToUpdate.getIndBaixado() != null) {
            notaDebitoEntity.setIndBaixado(notaDebitoToUpdate.getIndBaixado());
        }

        // 4. Campos adicionais do DTO
//        notaDebitoEntity.setCodigoVerificacao(notaDebitoToUpdate.getCodigoVerificacao());
//        notaDebitoEntity.setServico(notaDebitoToUpdate.getCodigoServico());
//        notaDebitoEntity.setOrdemServico(notaDebitoToUpdate.getOrdemServico());
//        notaDebitoEntity.setOrdemServicoLinha(notaDebitoToUpdate.getOrdemServicoLinha());

        // Conversões de campos numéricos
        try {
            if (notaDebitoToUpdate.getValorND() != null)
                notaDebitoEntity.setValorND(Double.parseDouble(notaDebitoToUpdate.getValorND()));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Erro ao converter valores numéricos no DTO", e);
        }

        // 6. Atualiza Upload vinculado
        UploadEntity upload = notaDebitoEntity.getUpload();
        if (upload != null) {
            upload.setSituacao(notaDebitoEntity.getStatus());
            upload.setMensagem(notaDebitoEntity.getMensagem());

            if (notaDebitoEntity.getStatus().name().equals("ACCEPTED")) {
                upload.setEditable(false);
                upload.setIndEditar("N");
            } else if (notaDebitoEntity.getStatus().name().equals("REJECTED")) {
                if (notaDebitoEntity.getMensagem() != null) {
                    upload.setEditable(!notaDebitoEntity.getMensagem().getCodigo().equals("207"));
                    upload.setIndEditar(notaDebitoEntity.getMensagem().getCodigo().equals("207") ? "N" : "S");

                    // Envia e-mail se necessário
                    if (upload.getUsuario().isNotifica() && sendMail) {
                        String subject = "Rec4Doc - Atualização da situação da nota";
                        Map<String, Object> templateModel = new HashMap<>();
                        templateModel.put("nome", upload.getUsuario().getNome());
                        templateModel.put("nota", upload.getNumeroNota());
                        templateModel.put("emissao", upload.getDataEmissao());
                        templateModel.put("estabelecimento", upload.getCliente().getNome());
                        templateModel.put("estabelecimento_cnpj", upload.getCliente().getId());
                        templateModel.put("status", upload.getSituacao().getLabel());
                        templateModel.put("observacao", upload.getObservacao());

                        emailSenderService.sendMessageUsingThymeleafTemplate(
                                upload.getUsuario().getEmail(),
                                subject, "notificacao-nota", templateModel);
                    }
                }
            }

            uploadService.saveUploadData(upload);
        }

        // 7. Persiste notaDebito
        this.saveNotaDebito(notaDebitoEntity);

        // 8. Historico
        this.saveNotaDebitoHistorico(
                notaDebitoEntity.getId(),
                "Alteração do status",
                "Integração",
                LocalDateTime.now()
        );
    }

    /**
     * Download de arquivo por filtro
     * Se tem lista de ids, desconsidera o filtro por atributos
     */
    public boolean updateStatusByWorksheet(MultipartFile fileToUpload, String userEmail) {
        UsuarioEntity usuario = usuarioService.findByEmail(userEmail);
        try {
            //Create Workbook instance holding reference to .xlsx file
            XSSFWorkbook workbook = new XSSFWorkbook(fileToUpload.getInputStream());

            //Get first/desired sheet from the workbook
            XSSFSheet sheet = workbook.getSheetAt(0);

            for (Row row : sheet) {
                if (row.getRowNum() > 0) {
                    // Row ID
                    Long id = (long) row.getCell(0).getNumericCellValue();

                    Optional<NotaDebitoEntity> notaDebitoEntityOptional = notaDebitoRepository.findById(id);
                    if (notaDebitoEntityOptional.isPresent()) {
                        NotaDebitoEntity notaDebitoEntity = notaDebitoEntityOptional.get();

                        // is to change
                        String modificar = getValueWorksheetCell(row.getCell(33));
                        if (modificar.equals("S")) {
                            boolean changedRecord = false;
                            boolean sendEmail = false;

                            // Invoice status
                            UploadStatus status = UploadStatus.forLabel(getValueWorksheetCell(row.getCell(36)));
                            if (status != null && !notaDebitoEntity.getStatus().equals(status)) {
                                notaDebitoEntity.setStatus(status);
                                changedRecord = true;
                            }

                            // Message
                            MensagemEntity mensagem = null;
                            String codigoMensagem = getValueWorksheetCell(row.getCell(37));
                            if (codigoMensagem != null) codigoMensagem = codigoMensagem.split("\\.")[0];
                            if (codigoMensagem != null && !codigoMensagem.isEmpty()) {
                                mensagem = mensagemService.get(codigoMensagem);
                                if (mensagem == null) {
                                    mensagem = notaDebitoEntity.getMensagem();
                                    log.info("Código mensagem {} inexistente. Alteração não realizada.", codigoMensagem);
                                }
                            }
                            if (this.notEqual(notaDebitoEntity.getMensagem(), mensagem)) {
                                sendEmail = true;
                                notaDebitoEntity.setMensagem(mensagem);
                                changedRecord = true;
                            }

                            // IndBaixado
                            String indBaixado = getValueWorksheetCell(row.getCell(41));
                            if (indBaixado.equalsIgnoreCase("S") || indBaixado.equalsIgnoreCase("N")) {
                                if (this.notEqual(notaDebitoEntity.getIndBaixado(), indBaixado)) {
                                    notaDebitoEntity.setIndBaixado(indBaixado.toUpperCase());
                                    changedRecord = true;
                                }
                            }

                            // IndIntegrado
                            String indIntegrado = getValueWorksheetCell(row.getCell(42));
                            if (indIntegrado.equalsIgnoreCase("S") || indIntegrado.equalsIgnoreCase("N")) {
                                if (this.notEqual(notaDebitoEntity.getIndIntegrado(), indIntegrado)) {
                                    notaDebitoEntity.setIndIntegrado(indIntegrado.toUpperCase());
                                    changedRecord = true;
                                }
                            }

                            if (changedRecord) {
                                UploadEntity upload = notaDebitoEntity.getUpload();
                                if (upload != null) {
                                    upload.setSituacao(notaDebitoEntity.getStatus());
                                    upload.setMensagem(notaDebitoEntity.getMensagem());
                                    if (notaDebitoEntity.getStatus().name().equals("ACCEPTED")) {
                                        upload.setIndExcluir("N");
                                        upload.setIndEditar("N");
                                        upload.setEditable(false);
                                    } else if (notaDebitoEntity.getStatus().name().equals("REJECTED")) {
                                        if (notaDebitoEntity.getMensagem() != null) {
                                            upload.setEditable(!notaDebitoEntity.getMensagem().getCodigo().equals("207"));
                                            upload.setIndEditar(notaDebitoEntity.getMensagem().getCodigo().equals("207") ? "N" : "S");

                                            // send email to supplier
                                            if (upload.getUsuario().isNotifica() && sendEmail) {
                                                String subject = "Rec4Doc - Atualização da situação da nota";
                                                Map<String, Object> templateModel = new HashMap<>();
                                                templateModel.put("nome", upload.getUsuario().getNome());
                                                templateModel.put("nota", upload.getNumeroNota());
                                                templateModel.put("emissao", upload.getDataEmissao());
                                                templateModel.put("estabelecimento", upload.getCliente().getNome());
                                                templateModel.put("contibuinte_cnpj", upload.getCliente().getId());
                                                templateModel.put("status", upload.getSituacao().getLabel());
                                                templateModel.put("observacao", upload.getObservacao());
                                                try {
                                                    emailSenderService.sendMessageUsingThymeleafTemplate(
                                                            upload.getUsuario().getEmail(),
                                                            subject, "notificacao-nota", templateModel);
                                                } catch (MessagingException e) {
                                                    throw new RuntimeException(e);
                                                }
                                            }
                                        }

                                    }
                                    uploadService.saveUploadData(upload);
                                }
                                this.saveNotaDebito(notaDebitoEntity);
                                // Save invoice history
                                this.saveNotaDebitoHistorico(
                                        notaDebitoEntity.getId(),
                                        "Alteração via planilha",
                                        usuario.getNome(),
                                        LocalDateTime.now()
                                );
                            }
                        }
                    }
                }
            }
            return true;
        } catch (IOException e) {
            log.error(e.toString());
            return false;
        }
    }

    private String buildUploadMessage(NotaDebitoEntity notaDebito) {
        String mensagem = null;
        if (notaDebito.getMensagem() != null) {
            mensagem = notaDebito.getMensagem().getCodigo() + " - " + notaDebito.getMensagem().getDescricao();
        }
        return mensagem;
    }

    public void confirmDownload(long id) {
        NotaDebitoEntity notaDebito = findById(id);
        notaDebito.setIndBaixado("S");
        this.saveNotaDebito(notaDebito);
        // Save invoice history
        this.saveNotaDebitoHistorico(
                notaDebito.getId(),
                "Download do XML",
                "Integração",
                LocalDateTime.now()
        );
    }

    private boolean notEqual(Object obj1, Object obj2) {
        return !Objects.equals(obj1, obj2);
    }

    private String getValueWorksheetCell(Cell cell) {
        String result = null;
        if (cell != null && cell.getCellType() != CellType.BLANK) {
            if (cell.getCellType() == CellType.NUMERIC) {
                result = DateUtil.isCellDateFormatted(cell)
                        ? String.valueOf(cell.getLocalDateTimeCellValue())
                        : String.valueOf(cell.getNumericCellValue());
            } else if (cell.getCellType() == CellType.STRING) {
                result = cell.getStringCellValue();
            }
        }
        return result;
    }

    public Page<NotaDebitoHistoricoEntity> getHistorico(Long notaDebito_id, Pageable pageable) {
        return notaDebitoHistoricoService.findByNotaDebitoId(notaDebito_id, pageable);
    }

}